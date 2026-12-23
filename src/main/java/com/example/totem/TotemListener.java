package com.example.totem;

import com.example.totem.PopBlast;
import com.example.totem.PopBoost;
import com.example.totem.PopSequence;
import com.example.totem.TotemAbilityCommand;
import com.example.totem.TotemItem;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;

public final class TotemListener
implements Listener {
    public static final long COOLDOWN_MS = 1800000L;
    public static final int COOLDOWN_TICKS = 36000;
    public static final int STRENGTH_TICKS = 18000;
    private final JavaPlugin plugin;
    private final TotemItem totem;
    private final PopBlast blast;
    private final PopSequence sequence;
    private final PopBoost boost;
    private final TotemAbilityCommand ability;

    public TotemListener(JavaPlugin plugin, TotemItem totem, PopBlast blast, PopSequence sequence, PopBoost boost, TotemAbilityCommand ability) {
        this.ability = ability;
        this.plugin = plugin;
        this.totem = totem;
        this.blast = blast;
        this.sequence = sequence;
        this.boost = boost;
    }

    @EventHandler(ignoreCancelled=true)
    public void onResurrect(EntityResurrectEvent event) {
        ItemStack used;
        boolean inMain;
        LivingEntity livingEntity = event.getEntity();
        if (!(livingEntity instanceof Player)) {
            return;
        }
        Player player = (Player)livingEntity;
        PlayerInventory inventory = player.getInventory();
        ItemStack main = inventory.getItemInMainHand();
        ItemStack off = inventory.getItemInOffHand();
        boolean bl = inMain = main.getType() == Material.TOTEM_OF_UNDYING;
        if (inMain) {
            used = main;
        } else if (off.getType() == Material.TOTEM_OF_UNDYING) {
            used = off;
        } else {
            return;
        }
        if (!this.totem.isTotemOfLife(used)) {
            return;
        }
        ItemStack claimed = this.totem.claim(used, player.getUniqueId());
        if (claimed != null) {
            used = claimed;
        }
        if (!this.totem.isReady(used)) {
            event.setCancelled(true);
            return;
        }
        ItemStack replacement = this.totem.withCooldown(used, System.currentTimeMillis() + 1800000L);
        this.announce(player);
        this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (inMain) {
                inventory.setItemInMainHand(replacement);
            } else {
                inventory.setItemInOffHand(replacement);
            }
            this.blast.unleash(player);
            this.afterglow(player);
            this.sequence.start(player);
            player.setCooldown(Material.TOTEM_OF_UNDYING, 36000);
        }, 1L);
    }

    private void afterglow(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 18000, 0, false, false, true));
        this.boost.apply(player);
    }

    @EventHandler(priority=EventPriority.LOW)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        boolean hadTotem = false;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack == null || !this.totem.isTotemOfLife(stack)) continue;
            hadTotem = true;
            break;
        }
        Player killer = player.getKiller();
        if (hadTotem && killer != null && !killer.getUniqueId().equals(player.getUniqueId())) {
            this.announceClaim(killer, player);
        }
        List drops = event.getDrops();
        for (int i = 0; i < drops.size(); ++i) {
            ItemStack drop = (ItemStack)drops.get(i);
            if (!this.totem.isTotemOfLife(drop)) continue;
            drops.set(i, this.totem.withoutCooldown(drop));
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; ++slot) {
            if (contents[slot] == null || !this.totem.isTotemOfLife(contents[slot])) continue;
            inventory.setItem(slot, this.totem.withoutCooldown(contents[slot]));
        }
        this.ability.resetCooldown(player.getUniqueId());
        player.setCooldown(Material.TOTEM_OF_UNDYING, 0);
    }

    private void announceClaim(Player killer, Player dead) {
        Component message = ((TextComponent)((TextComponent)((TextComponent)((TextComponent)((TextComponent)Component.text((String)"The Totem of Life has been claimed by ", (TextColor)NamedTextColor.GREEN).append((Component)Component.text((String)killer.getName(), (TextColor)NamedTextColor.DARK_GREEN))).append((Component)Component.text((String)", as the ", (TextColor)NamedTextColor.GREEN))).append((Component)Component.text((String)"Evoker King", (TextColor)NamedTextColor.DARK_GREEN))).append((Component)Component.text((String)" found ", (TextColor)NamedTextColor.GREEN))).append((Component)Component.text((String)dead.getName(), (TextColor)NamedTextColor.DARK_GREEN))).append((Component)Component.text((String)" too feeble to hold on to it.", (TextColor)NamedTextColor.GREEN));
        Bukkit.getServer().broadcast(message);
    }

    private void announce(Player holder) {
        String attacker = this.attackerName(holder);
        String text = attacker != null ? holder.getName() + " was saved from " + attacker + " by a divine force." : holder.getName() + " was saved from death by a divine force.";
        TextComponent message = Component.text((String)text, (TextColor)NamedTextColor.GREEN);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage((Component)message);
        }
    }

    private String attackerName(Player holder) {
        Projectile projectile;
        ProjectileSource shooter;
        Entity damager;
        EntityDamageEvent last = holder.getLastDamageCause();
        if (!(last instanceof EntityDamageByEntityEvent)) {
            return null;
        }
        EntityDamageByEntityEvent cause = (EntityDamageByEntityEvent)last;
        Entity source = damager = cause.getDamager();
        if (damager instanceof Projectile && (shooter = (projectile = (Projectile)damager).getShooter()) instanceof Entity) {
            Entity shooterEntity;
            source = shooterEntity = (Entity)shooter;
        }
        return source.getName();
    }
}

