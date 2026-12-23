package com.example.totem;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Pearls captured by the totem pop. A captured pearl flies straight (through walls) to
 * above the totem holder, dives into him and is stored here. The holder opens the vault by
 * right-clicking his Totem of Life inside his inventory screen (5 slot hopper GUI). Clicking a
 * pearl starts a timed pull that teleports the pearl's thrower to the holder.
 */
public final class PearlVault
implements Listener,
Runnable {
    /** Max pearls a holder can store. */
    public static final int SLOTS = 5;
    /** Stored pearls expire this long after being captured (1 min 30 s). */
    public static final long EXPIRE_MS = 90000L;
    /** The big red WARNING title lasts this long (1 s). */
    public static final int WARNING_TICKS = 20;
    /** Countdown shown after the warning: 8, 7, ... 1 then the teleport happens. */
    public static final int PULL_SECONDS = 8;
    /** After the pull is done the pearl visual lingers this long (10 s) and is then removed. */
    public static final int LINGER_TICKS = 200;
    public static final double FLY_SPEED = 1.3;
    public static final double DIVE_SPEED = 0.4;
    public static final double ABOVE_HEIGHT = 3.0;
    public static final int FLIGHT_MAX_TICKS = 400;

    private final JavaPlugin plugin;
    private final TotemItem totem;
    private final Map<UUID, List<Stored>> vaults = new HashMap<UUID, List<Stored>>();
    private final List<Flight> flights = new ArrayList<Flight>();
    private final Map<UUID, Pull> pulls = new HashMap<UUID, Pull>();
    private int tick;

    public PearlVault(JavaPlugin plugin, TotemItem totem) {
        this.plugin = plugin;
        this.totem = totem;
    }

    // ------------------------------------------------------------------ capture

    /** Called by the pop when an enemy pearl is inside the field. The pearl entity is consumed. */
    public void capture(Player holder, EnderPearl pearl, Player thrower) {
        Location at = pearl.getLocation().clone();
        pearl.remove();
        ItemDisplay display = this.spawnPearlDisplay(at);
        this.flights.add(new Flight(holder.getUniqueId(), thrower.getUniqueId(), thrower.getName(), display, at));
    }

    private ItemDisplay spawnPearlDisplay(Location at) {
        ItemDisplay display = (ItemDisplay)at.getWorld().spawn(at, ItemDisplay.class);
        display.setItemStack(new ItemStack(Material.ENDER_PEARL));
        display.setGlowing(true);
        display.setGlowColorOverride(PopSequence.PURPLE);
        display.setBillboard(Display.Billboard.CENTER);
        display.setTeleportDuration(2);
        display.setPersistent(false);
        display.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.7f, 0.7f, 0.7f), new AxisAngle4f()));
        return display;
    }

    private void flightStep() {
        Iterator<Flight> it = this.flights.iterator();
        while (it.hasNext()) {
            Flight f = it.next();
            Player holder = Bukkit.getPlayer(f.holderId);
            if (holder == null || !holder.isOnline() || holder.isDead() || holder.getWorld() != f.pos.getWorld() || ++f.ticks > 400 || !f.display.isValid()) {
                f.display.remove();
                it.remove();
                continue;
            }
            Location hl = holder.getLocation();
            Location target = f.diving ? hl.clone().add(0.0, 1.0, 0.0) : hl.clone().add(0.0, 3.0, 0.0);
            double speed = f.diving ? 0.4 : 1.3;
            Vector delta = target.toVector().subtract(f.pos.toVector());
            double dist = delta.length();
            if (dist <= speed) {
                f.pos.setX(target.getX());
                f.pos.setY(target.getY());
                f.pos.setZ(target.getZ());
                f.display.teleport(f.pos);
                if (!f.diving) {
                    f.diving = true;
                    continue;
                }
                this.arrive(f, holder);
                f.display.remove();
                it.remove();
                continue;
            }
            delta.multiply(speed / dist);
            f.pos.add(delta);
            f.display.teleport(f.pos);
            World w = f.pos.getWorld();
            w.spawnParticle(Particle.DUST, f.pos, 2, 0.1, 0.1, 0.1, 0.0, (Object)new Particle.DustOptions(PopSequence.PURPLE, 1.0f), true);
            w.spawnParticle(Particle.PORTAL, f.pos, 2, 0.1, 0.1, 0.1, 0.05);
        }
    }

    private void arrive(Flight f, Player holder) {
        Location at = holder.getLocation().add(0.0, 1.0, 0.0);
        World w = at.getWorld();
        List<Stored> list = this.vaults.computeIfAbsent(f.holderId, k -> new ArrayList<Stored>());
        this.purge(list);
        if (list.size() >= 5) {
            w.spawnParticle(Particle.DUST, at, 20, 0.4, 0.4, 0.4, 0.0, (Object)new Particle.DustOptions(PopSequence.DARK_PURPLE, 1.4f), true);
            holder.sendActionBar((Component)Component.text((String)"Pearl vault full - a captured pearl was lost", (TextColor)NamedTextColor.RED));
            return;
        }
        list.add(new Stored(f.owner, f.ownerName, System.currentTimeMillis() + 90000L));
        w.spawnParticle(Particle.PORTAL, at, 30, 0.4, 0.6, 0.4, 0.3);
        w.playSound(at, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.4f);
        holder.sendActionBar((Component)Component.text((String)("Captured " + f.ownerName + "'s pearl (" + list.size() + "/" + 5 + ")"), (TextColor)NamedTextColor.LIGHT_PURPLE));
        this.refreshGuis();
    }

    // ------------------------------------------------------------------ expiry / ticking

    @Override
    public void run() {
        ++this.tick;
        this.flightStep();
        if (this.tick % 20 == 0) {
            for (List<Stored> list : this.vaults.values()) {
                this.purge(list);
            }
            this.refreshGuis();
        }
    }

    private void purge(List<Stored> list) {
        long now = System.currentTimeMillis();
        list.removeIf(s -> s.expiresAt <= now);
    }

    // ------------------------------------------------------------------ GUI

    private static final class VaultHolder
    implements InventoryHolder {
        final UUID owner;
        Inventory inv;

        VaultHolder(UUID owner) {
            this.owner = owner;
        }

        @Override
        public Inventory getInventory() {
            return this.inv;
        }
    }

    private void open(Player player) {
        VaultHolder vh = new VaultHolder(player.getUniqueId());
        vh.inv = Bukkit.createInventory((InventoryHolder)vh, InventoryType.HOPPER, (Component)Component.text((String)"Captured Pearls", (TextColor)NamedTextColor.DARK_PURPLE));
        this.fill(vh);
        player.openInventory(vh.inv);
    }

    private void fill(VaultHolder vh) {
        List<Stored> list = this.vaults.get(vh.owner);
        if (list != null) {
            this.purge(list);
        }
        for (int i = 0; i < 5; ++i) {
            if (list != null && i < list.size()) {
                vh.inv.setItem(i, this.pearlItem(list.get(i)));
                continue;
            }
            vh.inv.setItem(i, this.filler());
        }
    }

    private void refreshGuis() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            InventoryHolder h = p.getOpenInventory().getTopInventory().getHolder();
            if (!(h instanceof VaultHolder)) continue;
            this.fill((VaultHolder)h);
        }
    }

    private ItemStack filler() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName((Component)Component.text((String)" "));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack pearlItem(Stored s) {
        ItemStack item = new ItemStack(Material.ENDER_PEARL);
        ItemMeta meta = item.getItemMeta();
        long secs = Math.max(0L, (s.expiresAt - System.currentTimeMillis() + 999L) / 1000L);
        Player owner = Bukkit.getPlayer(s.owner);
        boolean online = owner != null && owner.isOnline();
        meta.displayName(this.line(s.ownerName + "'s Captured Pearl", NamedTextColor.LIGHT_PURPLE, true));
        List<Component> lore = new ArrayList<Component>();
        lore.add(this.line("Expires in " + secs / 60L + "m " + secs % 60L + "s", NamedTextColor.YELLOW, false));
        if (online) {
            lore.add(this.line("Click to pull them to you (8s delay)", NamedTextColor.GREEN, false));
        } else {
            lore.add(this.line("Owner is offline", NamedTextColor.RED, false));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private Component line(String text, TextColor color, boolean bold) {
        return Component.text((String)text, (TextColor)color).decoration(TextDecoration.ITALIC, false).decoration(TextDecoration.BOLD, bold);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        Inventory top = event.getView().getTopInventory();
        InventoryHolder topHolder = top.getHolder();
        if (topHolder instanceof VaultHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() == top && event.getRawSlot() >= 0 && event.getRawSlot() < 5 && event.getClick().isMouseClick()) {
                this.pullFromSlot(player, (VaultHolder)topHolder, event.getRawSlot());
            }
            return;
        }
        if (event.getClick() != ClickType.RIGHT) {
            return;
        }
        Inventory clicked = event.getClickedInventory();
        if (clicked == null || clicked.getType() != InventoryType.PLAYER) {
            return;
        }
        if (!this.totem.isTotemOfLife(event.getCurrentItem())) {
            return;
        }
        ItemStack cursor = event.getCursor();
        if (cursor != null && cursor.getType() != Material.AIR) {
            return;
        }
        event.setCancelled(true);
        this.plugin.getServer().getScheduler().runTask((Plugin)this.plugin, () -> {
            if (player.isOnline()) {
                this.open(player);
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof VaultHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        this.vaults.remove(event.getEntity().getUniqueId());
    }

    // ------------------------------------------------------------------ pulling

    private void pullFromSlot(Player holder, VaultHolder vh, int slot) {
        if (!holder.getUniqueId().equals(vh.owner)) {
            return;
        }
        List<Stored> list = this.vaults.get(vh.owner);
        if (list != null) {
            this.purge(list);
        }
        if (list == null || slot >= list.size()) {
            this.fill(vh);
            return;
        }
        Stored s = list.get(slot);
        Player victim = Bukkit.getPlayer(s.owner);
        if (victim == null || !victim.isOnline() || victim.isDead()) {
            holder.sendActionBar((Component)Component.text((String)(s.ownerName + " is not available to pull"), (TextColor)NamedTextColor.RED));
            return;
        }
        if (this.pulls.containsKey(s.owner)) {
            holder.sendActionBar((Component)Component.text((String)(s.ownerName + " is already being pulled"), (TextColor)NamedTextColor.RED));
            return;
        }
        list.remove(slot);
        this.startPull(holder, victim);
        this.fill(vh);
        holder.sendActionBar((Component)Component.text((String)("Pulling " + victim.getName() + " in " + 8 + "s"), (TextColor)NamedTextColor.LIGHT_PURPLE));
    }

    private void startPull(Player holder, Player victim) {
        Location hover = holder.getLocation().add(0.0, 2.6, 0.0);
        Pull pull = new Pull(holder.getUniqueId(), victim.getUniqueId(), this.spawnPearlDisplay(hover));
        this.pulls.put(victim.getUniqueId(), pull);
        pull.task = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, (Runnable)pull, 0L, 1L);
    }

    private final class Pull
    implements Runnable {
        final UUID holderId;
        final UUID victimId;
        final ItemDisplay display;
        BukkitTask task;
        int elapsed;
        int doneAt = -1;

        Pull(UUID holderId, UUID victimId, ItemDisplay display) {
            this.holderId = holderId;
            this.victimId = victimId;
            this.display = display;
        }

        @Override
        public void run() {
            Player holder = Bukkit.getPlayer(this.holderId);
            Player victim = Bukkit.getPlayer(this.victimId);
            if (holder == null || !holder.isOnline() || holder.isDead() || !this.display.isValid()) {
                this.end();
                return;
            }
            if (this.doneAt < 0 && (victim == null || !victim.isOnline() || victim.isDead())) {
                this.end();
                return;
            }
            Location hover = holder.getLocation().add(0.0, 2.6 + 0.2 * Math.sin((double)this.elapsed * 0.2), 0.0);
            this.display.teleport(hover);
            if (this.doneAt >= 0) {
                if (this.elapsed - this.doneAt >= 200) {
                    this.end();
                    return;
                }
                ++this.elapsed;
                return;
            }
            if (this.elapsed == 0) {
                victim.showTitle(Title.title((Component)Component.text((String)"WARNING", (TextColor)NamedTextColor.RED, new TextDecoration[]{TextDecoration.BOLD}), (Component)Component.empty(), Title.Times.times((Duration)Duration.ZERO, (Duration)Duration.ofMillis(1000L), (Duration)Duration.ZERO)));
                victim.playSound(victim.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 1.0f, 0.8f);
            } else if (this.elapsed >= 20 && (this.elapsed - 20) % 20 == 0) {
                int step = (this.elapsed - 20) / 20;
                int remaining = 8 - step;
                if (remaining > 0) {
                    victim.showTitle(Title.title((Component)Component.text((String)("CAPTURED PEARL PULLING IN " + remaining), (TextColor)NamedTextColor.RED, new TextDecoration[]{TextDecoration.BOLD}), (Component)Component.empty(), Title.Times.times((Duration)Duration.ZERO, (Duration)Duration.ofMillis(1100L), (Duration)Duration.ZERO)));
                    victim.playSound(victim.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 0.5f + 0.1f * (float)step);
                } else {
                    this.complete(holder, victim);
                    return;
                }
            }
            ++this.elapsed;
        }

        private void complete(Player holder, Player victim) {
            Location from = victim.getLocation();
            Location dest = holder.getLocation();
            if (victim.isInsideVehicle()) {
                victim.leaveVehicle();
            }
            victim.clearTitle();
            if (from.getWorld() != null) {
                from.getWorld().spawnParticle(Particle.PORTAL, from.clone().add(0.0, 1.0, 0.0), 40, 0.4, 0.8, 0.4, 0.3);
                from.getWorld().playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
            }
            victim.teleport(dest, PlayerTeleportEvent.TeleportCause.PLUGIN);
            dest.getWorld().spawnParticle(Particle.PORTAL, dest.clone().add(0.0, 1.0, 0.0), 40, 0.4, 0.8, 0.4, 0.3);
            dest.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
            PearlVault.this.pulls.remove(this.victimId, this);
            this.doneAt = this.elapsed;
            ++this.elapsed;
        }

        void end() {
            if (this.task != null) {
                this.task.cancel();
            }
            if (this.display.isValid()) {
                Location l = this.display.getLocation();
                l.getWorld().spawnParticle(Particle.DUST, l, 15, 0.3, 0.3, 0.3, 0.0, (Object)new Particle.DustOptions(PopSequence.PURPLE, 1.2f), true);
                this.display.remove();
            }
            if (PearlVault.this.pulls.remove(this.victimId, this) && this.doneAt < 0) {
                Player victim = Bukkit.getPlayer(this.victimId);
                if (victim != null && victim.isOnline()) {
                    victim.clearTitle();
                }
            }
        }
    }

    public void shutdown() {
        for (Flight f : this.flights) {
            f.display.remove();
        }
        this.flights.clear();
        for (Pull p : new ArrayList<Pull>(this.pulls.values())) {
            p.end();
        }
        this.pulls.clear();
        this.vaults.clear();
    }

    // ------------------------------------------------------------------ data

    private static final class Stored {
        final UUID owner;
        final String ownerName;
        final long expiresAt;

        Stored(UUID owner, String ownerName, long expiresAt) {
            this.owner = owner;
            this.ownerName = ownerName;
            this.expiresAt = expiresAt;
        }
    }

    private static final class Flight {
        final UUID holderId;
        final UUID owner;
        final String ownerName;
        final ItemDisplay display;
        final Location pos;
        boolean diving;
        int ticks;

        Flight(UUID holderId, UUID owner, String ownerName, ItemDisplay display, Location pos) {
            this.holderId = holderId;
            this.owner = owner;
            this.ownerName = ownerName;
            this.display = display;
            this.pos = pos;
        }
    }
}
