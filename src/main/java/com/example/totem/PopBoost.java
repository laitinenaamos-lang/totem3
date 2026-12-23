package com.example.totem;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public final class PopBoost
implements Listener {
    public static final double TARGET_MAX_HEALTH = 30.0;
    public static final double GOLDEN_HEARTS_HP = 10.0;
    public static final int DURATION_TICKS = 1200;
    public static final int REGEN_AMPLIFIER = 1;
    private final JavaPlugin plugin;
    private final NamespacedKey modifierKey;
    private final Map<UUID, BukkitTask> active = new HashMap<UUID, BukkitTask>();

    public PopBoost(JavaPlugin plugin) {
        this.plugin = plugin;
        this.modifierKey = new NamespacedKey((Plugin)plugin, "pop_max_health");
    }

    public void apply(Player player) {
        this.end(player);
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null) {
            double extra = 30.0 - max.getBaseValue();
            max.addModifier(new AttributeModifier(this.modifierKey, extra, AttributeModifier.Operation.ADD_NUMBER));
            player.setHealth(Math.min(max.getValue(), 30.0));
        }
        player.removePotionEffect(PotionEffectType.ABSORPTION);
        player.setAbsorptionAmount(10.0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 1200, 1, false, false, true));
        BukkitTask task = Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.end(player), 1200L);
        this.active.put(player.getUniqueId(), task);
    }

    public void end(Player player) {
        AttributeInstance max;
        boolean wasActive;
        BukkitTask task = this.active.remove(player.getUniqueId());
        boolean bl = wasActive = task != null;
        if (task != null) {
            task.cancel();
        }
        if ((max = player.getAttribute(Attribute.MAX_HEALTH)) != null) {
            boolean removed = false;
            for (AttributeModifier modifier : max.getModifiers()) {
                if (!modifier.getKey().equals((Object)this.modifierKey)) continue;
                max.removeModifier(modifier);
                removed = true;
            }
            if (removed && player.getHealth() > max.getValue()) {
                player.setHealth(max.getValue());
            }
        }
        if (wasActive && !player.hasPotionEffect(PotionEffectType.ABSORPTION)) {
            player.setAbsorptionAmount(0.0);
        }
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.end(player);
        }
        this.active.clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.end(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        this.end(event.getEntity());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.end(event.getPlayer());
    }
}

