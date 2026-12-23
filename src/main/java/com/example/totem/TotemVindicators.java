package com.example.totem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vindicator;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class TotemVindicators
implements Listener,
Runnable {
    public static final int COUNT = 2;
    public static final double SPREAD = 0.3;
    public static final double FOLLOW_RANGE = 40.0;
    public static final double RANGE = 40.0;
    public static final double RANGE_SQUARED = 1600.0;
    public static final double EXTRA_HEALTH = 20.0;
    private final JavaPlugin plugin;
    private final NamespacedKey ownerKey;
    private final HashMap<UUID, List<Vindicator>> summoned = new HashMap();

    public TotemVindicators(JavaPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey((Plugin)plugin, "vindicator_owner");
    }

    public void summon(Player owner) {
        List<Vindicator> old = this.summoned.remove(owner.getUniqueId());
        if (old != null) {
            for (Vindicator vindicator : old) {
                if (!vindicator.isValid()) continue;
                vindicator.remove();
            }
        }
        World world = owner.getWorld();
        Location at = owner.getLocation();
        ArrayList<Vindicator> fresh = new ArrayList<Vindicator>();
        for (int i = 0; i < 2; ++i) {
            double side = i % 2 == 0 ? -0.3 : 0.3;
            Vindicator vindicator = (Vindicator)world.spawn(new Location(world, at.getX() + side, at.getY(), at.getZ(), at.getYaw(), at.getPitch()), Vindicator.class);
            this.equip(vindicator);
            vindicator.getPersistentDataContainer().set(this.ownerKey, PersistentDataType.STRING, (Object)owner.getUniqueId().toString());
            fresh.add(vindicator);
        }
        this.summoned.put(owner.getUniqueId(), fresh);
        this.retarget(owner.getUniqueId(), fresh);
    }

    private void equip(Vindicator vindicator) {
        EntityEquipment equipment;
        ItemStack axe = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta meta = axe.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.SHARPNESS, 5, true);
            axe.setItemMeta(meta);
        }
        if ((equipment = vindicator.getEquipment()) != null) {
            equipment.setItemInMainHand(axe);
            equipment.setItemInMainHandDropChance(0.0f);
        }
        vindicator.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, -1, 0, false, true, true));
        vindicator.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, -1, 0, false, true, true));
        vindicator.setCanPickupItems(false);
        vindicator.setRemoveWhenFarAway(true);
        this.widenFollowRange(vindicator);
        this.addExtraHealth(vindicator);
    }

    private void widenFollowRange(Vindicator vindicator) {
        try {
            AttributeInstance range = vindicator.getAttribute(Attribute.FOLLOW_RANGE);
            if (range != null) {
                range.setBaseValue(40.0);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void addExtraHealth(Vindicator vindicator) {
        AttributeInstance max = vindicator.getAttribute(Attribute.MAX_HEALTH);
        if (max != null) {
            max.setBaseValue(max.getBaseValue() + 20.0);
            vindicator.setHealth(max.getValue());
        }
    }

    @Override
    public void run() {
        Iterator<Map.Entry<UUID, List<Vindicator>>> it = this.summoned.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, List<Vindicator>> entry = it.next();
            entry.getValue().removeIf(v -> !v.isValid());
            if (entry.getValue().isEmpty()) {
                it.remove();
                continue;
            }
            this.retarget(entry.getKey(), entry.getValue());
        }
    }

    private void retarget(UUID ownerId, List<Vindicator> vindicators) {
        for (Vindicator vindicator : vindicators) {
            if (!vindicator.isValid()) continue;
            Location at = vindicator.getLocation();
            Player best = null;
            double bestDistance = 1600.0;
            for (Player player : Bukkit.getOnlinePlayers()) {
                double distance;
                Location where;
                GameMode mode;
                if (player.getUniqueId().equals(ownerId) || player.isDead() || (mode = player.getGameMode()) != GameMode.SURVIVAL && mode != GameMode.ADVENTURE || !(where = player.getLocation()).getWorld().equals((Object)at.getWorld()) || !((distance = where.distanceSquared(at)) < bestDistance)) continue;
                best = player;
                bestDistance = distance;
            }
            vindicator.setTarget(best);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onTarget(EntityTargetEvent event) {
        String ownerId = this.ownerOf(event.getEntity());
        if (ownerId == null) {
            return;
        }
        Entity target = event.getTarget();
        if (target != null && target.getUniqueId().toString().equals(ownerId)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onDamage(EntityDamageByEntityEvent event) {
        String ownerId = this.ownerOf(event.getDamager());
        if (ownerId == null) {
            return;
        }
        if (event.getEntity().getUniqueId().toString().equals(ownerId)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (this.ownerOf((Entity)entity) == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
    }

    private String ownerOf(Entity entity) {
        return (String)entity.getPersistentDataContainer().get(this.ownerKey, PersistentDataType.STRING);
    }
}

