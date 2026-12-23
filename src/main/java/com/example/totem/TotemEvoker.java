package com.example.totem;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Evoker;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Firework;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Spellcaster;
import org.bukkit.entity.Vex;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class TotemEvoker
implements Listener,
Runnable {
    public static final double FIELD_RADIUS = 5.0;
    public static final double FIELD_RADIUS_SQUARED = 25.0;
    public static final double FOLLOW_DISTANCE = 8.0;
    public static final double TELEPORT_DISTANCE = 32.0;
    public static final int HITS_TO_BREAK = 5;
    public static final int EVOKER_COUNT = 1;
    public static final long LIFETIME_MS = 300000L;
    public static final int FIELD_SLOWNESS_AMPLIFIER = 1;
    public static final double MAX_HEALTH = 40.0;
    public static final double TOTEM_HEIGHT_ABOVE_HEAD = 1.0;
    public static final float HITBOX_SIZE = 0.6f;
    public static final int HIT_GAP_TICKS = 8;
    public static final double TARGET_RANGE = 24.0;
    private final JavaPlugin plugin;
    private final NamespacedKey ownerKey;
    private final NamespacedKey partKey;
    private final HashMap<UUID, Guard> guards = new HashMap();

    public TotemEvoker(JavaPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey((Plugin)plugin, "evoker_owner");
        this.partKey = new NamespacedKey((Plugin)plugin, "evoker_totem_part");
    }

    public void summon(Player owner) {
        this.clearSummons(owner.getUniqueId());
        for (int i = 0; i < 1; ++i) {
            this.spawnEvoker(owner, i % 2 == 0 ? 1.5 : -1.5);
        }
    }

    private void clearSummons(UUID ownerId) {
        for (Guard guard : new ArrayList<Guard>(this.guards.values())) {
            if (!guard.owner.equals(ownerId)) continue;
            this.guards.remove(guard.evoker.getUniqueId());
            this.discard(guard);
        }
    }

    private void spawnEvoker(Player owner, double side) {
        World world = owner.getWorld();
        Location at = owner.getLocation();
        Location spot = new Location(world, at.getX() + side, at.getY(), at.getZ(), at.getYaw(), at.getPitch());
        String ownerId = owner.getUniqueId().toString();
        Evoker evoker = (Evoker)world.spawn(spot, Evoker.class, e -> {
            e.getPersistentDataContainer().set(this.ownerKey, PersistentDataType.STRING, (Object)ownerId);
            e.setPersistent(false);
            e.setRemoveWhenFarAway(false);
            e.setCanPickupItems(false);
            AttributeInstance max = e.getAttribute(Attribute.MAX_HEALTH);
            if (max != null) {
                max.setBaseValue(40.0);
            }
            e.setHealth(40.0);
            e.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, -1, 0, false, true, true));
            AttributeInstance range = e.getAttribute(Attribute.FOLLOW_RANGE);
            if (range != null) {
                range.setBaseValue(32.0);
            }
        });
        Guard guard = new Guard(owner.getUniqueId(), evoker, side);
        this.spawnTotem(guard, evoker.getUniqueId().toString());
        this.guards.put(evoker.getUniqueId(), guard);
        this.retarget(guard, owner);
    }

    private double totemCenterY(Evoker evoker) {
        return evoker.getLocation().getY() + evoker.getHeight() + 1.0;
    }

    private void spawnTotem(Guard guard, String ownerId) {
        Evoker evoker = guard.evoker;
        Location base = evoker.getLocation();
        World world = base.getWorld();
        double centerY = this.totemCenterY(evoker);
        guard.totem = (ItemDisplay)world.spawn(new Location(world, base.getX(), centerY, base.getZ()), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.TOTEM_OF_UNDYING));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setBillboard(Display.Billboard.CENTER);
            d.setPersistent(false);
            d.setTeleportDuration(2);
            d.setGlowing(true);
            d.setGlowColorOverride(Color.fromRGB((int)170, (int)0, (int)255));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(1.2f, 1.2f, 1.2f), new AxisAngle4f()));
            d.getPersistentDataContainer().set(this.partKey, PersistentDataType.STRING, (Object)ownerId);
        });
        guard.hitbox = (Interaction)world.spawn(new Location(world, base.getX(), centerY - (double)0.3f, base.getZ()), Interaction.class, i -> {
            i.setInteractionWidth(0.6f);
            i.setInteractionHeight(0.6f);
            i.setResponsive(true);
            i.setPersistent(false);
            i.getPersistentDataContainer().set(this.partKey, PersistentDataType.STRING, (Object)ownerId);
        });
    }

    @Override
    public void run() {
        long now = System.currentTimeMillis();
        for (Guard guard : new ArrayList<Guard>(this.guards.values())) {
            if (!this.guards.containsKey(guard.evoker.getUniqueId())) continue;
            Player owner = Bukkit.getPlayer((UUID)guard.owner);
            if (!guard.evoker.isValid()) {
                if (guard.totem != null && guard.totem.isValid() && !guard.breaking) {
                    this.beaconDeactivate(guard.totem.getLocation());
                }
                this.removeParts(guard);
                this.guards.remove(guard.evoker.getUniqueId());
                continue;
            }
            if (owner == null || !owner.isOnline() || owner.isDead() || now - guard.spawnedAt >= 300000L) {
                this.discard(guard);
                this.guards.remove(guard.evoker.getUniqueId());
                continue;
            }
            ++guard.age;
            this.upkeep(guard, owner);
        }
    }

    private void upkeep(Guard guard, Player owner) {
        Evoker evoker = guard.evoker;
        evoker.setSpell(Spellcaster.Spell.SUMMON_VEX);
        Location at = evoker.getLocation();
        double centerY = this.totemCenterY(evoker);
        World world = at.getWorld();
        if (guard.totem != null && guard.totem.isValid()) {
            guard.totem.teleport(new Location(world, at.getX(), centerY, at.getZ()));
        }
        if (guard.hitbox != null && guard.hitbox.isValid()) {
            guard.hitbox.teleport(new Location(world, at.getX(), centerY - (double)0.3f, at.getZ()));
            this.pollHitboxAttack(guard);
        }
        this.freezeProjectiles(evoker, owner);
        if (guard.age % 3 == 0) {
            this.drawField(evoker, guard.age);
        }
        if (guard.age % 5 == 0) {
            this.slowField(evoker, owner);
        }
        if (guard.age % 10 == 0) {
            this.follow(guard, owner);
            this.retarget(guard, owner);
        }
    }

    private void pollHitboxAttack(Guard guard) {
        Player attacker;
        Interaction.PreviousInteraction last = guard.hitbox.getLastAttack();
        if (last == null || last.getTimestamp() == guard.lastAttackStamp) {
            return;
        }
        guard.lastAttackStamp = last.getTimestamp();
        Player player = attacker = last.getPlayer() == null ? null : last.getPlayer().getPlayer();
        if (attacker != null) {
            this.registerHit(guard, attacker);
        }
    }

    private void follow(Guard guard, Player owner) {
        Evoker evoker = guard.evoker;
        Location from = evoker.getLocation();
        Location to = owner.getLocation();
        if (!from.getWorld().equals((Object)to.getWorld()) || from.distanceSquared(to) > 1024.0) {
            evoker.teleport(to.clone().add(guard.side, 0.0, 0.0));
            return;
        }
        if (from.distanceSquared(to) > 64.0) {
            evoker.getPathfinder().moveTo(to, 1.2);
        }
    }

    private void retarget(Guard guard, Player owner) {
        Evoker evoker = guard.evoker;
        Location at = evoker.getLocation();
        Player best = null;
        double bestDistance = 576.0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            double distance;
            Location where;
            GameMode mode;
            if (player.getUniqueId().equals(owner.getUniqueId()) || player.isDead() || (mode = player.getGameMode()) != GameMode.SURVIVAL && mode != GameMode.ADVENTURE || !(where = player.getLocation()).getWorld().equals((Object)at.getWorld()) || !((distance = where.distanceSquared(at)) < bestDistance)) continue;
            best = player;
            bestDistance = distance;
        }
        evoker.setTarget(best);
    }

    private void slowField(Evoker evoker, Player owner) {
        Location at = evoker.getLocation();
        double cx = at.getX();
        double cy = at.getY() + 1.0;
        double cz = at.getZ();
        for (Player player : at.getWorld().getPlayers()) {
            double dz;
            double dy;
            Location l;
            double dx;
            if (player.getUniqueId().equals(owner.getUniqueId()) || player.isDead() || player.getGameMode() == GameMode.SPECTATOR || !((dx = (l = player.getLocation()).getX() - cx) * dx + (dy = l.getY() + player.getHeight() / 2.0 - cy) * dy + (dz = l.getZ() - cz) * dz <= 25.0)) continue;
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 1, false, false, true));
        }
    }

    private void drawField(Evoker evoker, int age) {
        Location c = evoker.getLocation().add(0.0, 1.0, 0.0);
        World world = c.getWorld();
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB((int)150, (int)50, (int)230), 1.2f);
        int points = 72;
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        double spin = (double)age * 0.03;
        for (int i = 0; i < points; ++i) {
            double y = 1.0 - (double)i / (double)(points - 1) * 2.0;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = golden * (double)i + spin;
            world.spawnParticle(Particle.DUST, c.getX() + Math.cos(theta) * ring * 5.0, c.getY() + y * 5.0, c.getZ() + Math.sin(theta) * ring * 5.0, 1, 0.0, 0.0, 0.0, 0.0, (Object)dust);
        }
    }

    private void freezeProjectiles(Evoker evoker, Player owner) {
        Location at = evoker.getLocation();
        double cx = at.getX();
        double cy = at.getY() + 1.0;
        double cz = at.getZ();
        for (Entity entity : evoker.getNearbyEntities(13.0, 13.0, 13.0)) {
            double t;
            double c;
            double b;
            double disc;
            double pz;
            double py;
            Projectile projectile;
            if (!(entity instanceof Projectile) || !this.isAffected(projectile = (Projectile)entity) || this.isOwners(projectile, owner)) continue;
            Location loc = projectile.getLocation();
            Vector v = projectile.getVelocity();
            double px = loc.getX() - cx;
            if (px * px + (py = loc.getY() - cy) * py + (pz = loc.getZ() - cz) * pz <= 25.0) {
                this.hold(projectile);
                continue;
            }
            double a = v.lengthSquared();
            if (a < 1.0E-9 || (disc = (b = 2.0 * (v.getX() * px + v.getY() * py + v.getZ() * pz)) * b - 4.0 * a * (c = px * px + py * py + pz * pz - 25.0)) < 0.0 || (t = (-b - Math.sqrt(disc)) / (2.0 * a)) < 0.0 || t > 1.0) continue;
            double entry = Math.min(1.0, t + 0.02);
            projectile.teleport(new Location(loc.getWorld(), loc.getX() + v.getX() * entry, loc.getY() + v.getY() * entry, loc.getZ() + v.getZ() * entry, loc.getYaw(), loc.getPitch()));
            this.hold(projectile);
        }
    }

    private void hold(Projectile projectile) {
        projectile.setVelocity(new Vector(0.0, -0.02, 0.0));
    }

    private boolean isAffected(Projectile projectile) {
        return !(projectile instanceof FishHook) && !(projectile instanceof Firework);
    }

    private boolean isOwners(Projectile projectile, Player owner) {
        Player p;
        ProjectileSource shooter = projectile.getShooter();
        return shooter instanceof Player && (p = (Player)shooter).getUniqueId().equals(owner.getUniqueId());
    }

    @EventHandler(ignoreCancelled=true)
    public void onLaunch(ProjectileLaunchEvent event) {
        Projectile projectile;
        Projectile projectile2 = event.getEntity();
        if (!(projectile2 instanceof Projectile) || !this.isAffected(projectile = projectile2)) {
            return;
        }
        Location loc = projectile.getLocation();
        for (Guard guard : this.guards.values()) {
            Player p;
            ProjectileSource shooter;
            double dz;
            double dy;
            double dx;
            Location at = guard.evoker.getLocation();
            if (!at.getWorld().equals((Object)loc.getWorld()) || (dx = loc.getX() - at.getX()) * dx + (dy = loc.getY() - (at.getY() + 1.0)) * dy + (dz = loc.getZ() - at.getZ()) * dz > 25.0 || (shooter = projectile.getShooter()) instanceof Player && (p = (Player)shooter).getUniqueId().equals(guard.owner)) continue;
            this.hold(projectile);
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Evoker evoker;
        Entity target = event.getAttacked();
        Player attacker = event.getPlayer();
        if (target instanceof Interaction) {
            String ownerId = (String)target.getPersistentDataContainer().get(this.partKey, PersistentDataType.STRING);
            if (ownerId == null) {
                return;
            }
            event.setCancelled(true);
            Guard guard = this.guards.get(UUID.fromString(ownerId));
            if (guard != null) {
                this.registerHit(guard, attacker);
            }
            return;
        }
        if (target instanceof Evoker && (evoker = (Evoker)target).getPersistentDataContainer().has(this.ownerKey, PersistentDataType.STRING)) {
            Guard guard = this.guardOf(evoker);
            if (guard == null || guard.breaking || attacker.getUniqueId().equals(guard.owner)) {
                return;
            }
            event.setCancelled(true);
            this.anvil(evoker);
        }
    }

    private void registerHit(Guard guard, Player attacker) {
        if (guard.breaking || attacker.getUniqueId().equals(guard.owner)) {
            return;
        }
        if (guard.age - guard.lastHit < 8) {
            return;
        }
        guard.lastHit = guard.age;
        ++guard.hits;
        Location totem = guard.totem.getLocation();
        World world = totem.getWorld();
        world.playSound(totem, Sound.ENTITY_PLAYER_HURT, SoundCategory.HOSTILE, 1.0f, 1.3f);
        world.playSound(totem, Sound.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.HOSTILE, 1.0f, 1.0f);
        this.anvil(guard.evoker);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, totem, 15, 0.2, 0.2, 0.2, 0.2);
        if (guard.hits >= 5) {
            this.breakTotem(guard, attacker);
        } else {
            attacker.sendActionBar((Component)Component.text((String)("The totem cracks (" + guard.hits + "/5)"), (TextColor)NamedTextColor.LIGHT_PURPLE));
        }
    }

    private void anvil(Evoker evoker) {
        evoker.getWorld().playSound(evoker.getLocation(), Sound.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.7f, 1.0f);
    }

    private void beaconDeactivate(Location at) {
        World world = at.getWorld();
        for (Player player : world.getPlayers()) {
            if (!(player.getLocation().distanceSquared(at) <= 2304.0)) continue;
            player.playSound(at, Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.MASTER, 3.0f, 1.0f);
        }
    }

    private void breakTotem(Guard guard, Player attacker) {
        guard.breaking = true;
        Location totem = guard.totem.getLocation();
        World world = totem.getWorld();
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, totem, 80, 0.4, 0.4, 0.4, 0.5);
        world.playSound(totem, Sound.ITEM_TOTEM_USE, SoundCategory.HOSTILE, 1.0f, 1.0f);
        world.playSound(totem, Sound.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 2.0f, 0.7f);
        this.beaconDeactivate(totem);
        Location c = guard.evoker.getLocation().add(0.0, 1.0, 0.0);
        for (int i = 0; i < 90; ++i) {
            double y = 1.0 - (double)i / 89.0 * 2.0;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = (double)i * Math.PI * (3.0 - Math.sqrt(5.0));
            world.spawnParticle(Particle.END_ROD, c.getX() + Math.cos(theta) * ring * 5.0, c.getY() + y * 5.0, c.getZ() + Math.sin(theta) * ring * 5.0, 1, 0.1, 0.1, 0.1, 0.05);
        }
        this.removeParts(guard);
        this.guards.remove(guard.evoker.getUniqueId());
        guard.evoker.damage(100000.0, (Entity)attacker);
        if (guard.evoker.isValid()) {
            guard.evoker.setHealth(0.0);
        }
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Evoker)) {
            return;
        }
        Evoker evoker = (Evoker)entity;
        Guard guard = this.guardOf(evoker);
        if (guard == null || guard.breaking) {
            return;
        }
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.VOID || cause == EntityDamageEvent.DamageCause.KILL) {
            return;
        }
        if (event instanceof EntityDamageByEntityEvent) {
            Projectile projectile;
            ProjectileSource projectileSource;
            EntityDamageByEntityEvent byEntity = (EntityDamageByEntityEvent)event;
            Entity damager = byEntity.getDamager();
            if (damager instanceof Projectile && (projectileSource = (projectile = (Projectile)damager).getShooter()) instanceof Entity) {
                Entity shooter;
                damager = shooter = (Entity)projectileSource;
            }
            if (damager.getUniqueId().equals(guard.owner)) {
                return;
            }
        }
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled=true)
    public void onVexSpell(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Vex) || event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.SPELL) {
            return;
        }
        Location at = event.getLocation();
        for (Guard guard : this.guards.values()) {
            if (!guard.evoker.isValid() || !guard.evoker.getWorld().equals((Object)at.getWorld()) || !(guard.evoker.getLocation().distanceSquared(at) < 256.0)) continue;
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onTarget(EntityTargetEvent event) {
        Entity source = event.getEntity();
        Entity target = event.getTarget();
        if (target == null) {
            return;
        }
        String ownerId = (String)source.getPersistentDataContainer().get(this.ownerKey, PersistentDataType.STRING);
        if (ownerId != null) {
            if (target.getUniqueId().toString().equals(ownerId)) {
                event.setCancelled(true);
            }
            return;
        }
        if (source instanceof Vex && this.isOwnersEvokerNear(source, target.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onHurtOwner(EntityDamageByEntityEvent event) {
        EvokerFangs fangs;
        LivingEntity livingEntity;
        Entity victim = event.getEntity();
        Entity damager = event.getDamager();
        if (damager instanceof EvokerFangs && (livingEntity = (fangs = (EvokerFangs)damager).getOwner()) instanceof Evoker) {
            Evoker evoker = (Evoker)livingEntity;
            String ownerId = (String)evoker.getPersistentDataContainer().get(this.ownerKey, PersistentDataType.STRING);
            if (ownerId != null && victim.getUniqueId().toString().equals(ownerId)) {
                event.setCancelled(true);
            }
            return;
        }
        if (damager instanceof Vex && this.isOwnersEvokerNear(damager, victim.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    private boolean isOwnersEvokerNear(Entity vex, UUID player) {
        Location b = vex.getLocation();
        for (Guard guard : this.guards.values()) {
            Location a;
            if (!guard.owner.equals(player) || !guard.evoker.isValid() || !(a = guard.evoker.getLocation()).getWorld().equals((Object)b.getWorld()) || !(a.distanceSquared(b) < 1600.0)) continue;
            return true;
        }
        return false;
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.getPersistentDataContainer().has(this.ownerKey, PersistentDataType.STRING)) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
    }

    private Guard guardOf(Evoker evoker) {
        Guard guard = this.guards.get(evoker.getUniqueId());
        return guard != null && guard.evoker.equals((Object)evoker) ? guard : null;
    }

    private void removeParts(Guard guard) {
        if (guard.totem != null && guard.totem.isValid()) {
            guard.totem.remove();
        }
        if (guard.hitbox != null && guard.hitbox.isValid()) {
            guard.hitbox.remove();
        }
    }

    private void discard(Guard guard) {
        this.removeParts(guard);
        if (guard.evoker.isValid()) {
            guard.evoker.remove();
        }
    }

    public void shutdown() {
        for (Guard guard : new ArrayList<Guard>(this.guards.values())) {
            this.discard(guard);
        }
        this.guards.clear();
    }

    private static final class Guard {
        final UUID owner;
        final Evoker evoker;
        final double side;
        final long spawnedAt = System.currentTimeMillis();
        ItemDisplay totem;
        Interaction hitbox;
        int hits;
        int age;
        int lastHit = -1000;
        long lastAttackStamp = -1L;
        boolean breaking;

        Guard(UUID owner, Evoker evoker, double side) {
            this.owner = owner;
            this.evoker = evoker;
            this.side = side;
        }
    }
}

