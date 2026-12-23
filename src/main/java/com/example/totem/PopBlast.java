package com.example.totem;

import com.example.totem.TrueDamage;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

public final class PopBlast
implements Listener {
    public static final int TNT_COUNT = 5;
    public static final double RING_RADIUS = 3.0;
    public static final int FUSE_TICKS = 10;
    public static final float TNT_POWER = 2.5f;
    public static final double BLAST_RADIUS = 5.0;
    public static final double TNT_DAMAGE = 5.0;
    public static final int BEAM_RANGE = 45;
    public static final double BEAM_WIDTH = 1.5;
    public static final double BEAM_DAMAGE = 4.0;
    public static final int CREEPER_COUNT = 3;
    public static final double CREEPER_DISTANCE = 2.0;
    public static final int CREEPER_FUSE_TICKS = 10;
    public static final double CREEPER_DAMAGE_CAP = 6.0;
    private final NamespacedKey tntKey;
    private final NamespacedKey creeperKey;

    public PopBlast(Plugin plugin) {
        this.tntKey = new NamespacedKey(plugin, "popblast_tnt");
        this.creeperKey = new NamespacedKey(plugin, "popblast_creeper");
    }

    public void unleash(Player holder) {
        this.tnt(holder);
        this.creepers(holder);
        this.beam(holder);
    }

    private void creepers(Player holder) {
        World world = holder.getWorld();
        Location center = holder.getLocation();
        double phase = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2);
        for (int i = 0; i < 3; ++i) {
            double angle = phase + (double)i * 2.0943951023931953;
            Location spot = new Location(world, center.getX() + Math.cos(angle) * 2.0, center.getY(), center.getZ() + Math.sin(angle) * 2.0, (float)Math.toDegrees(angle) + 90.0f, 0.0f);
            Creeper creeper = (Creeper)world.spawn(spot, Creeper.class, c -> {
                c.setPowered(true);
                c.setAI(false);
                c.setInvulnerable(true);
                c.setPersistent(false);
                c.setMaxFuseTicks(10);
                c.setFuseTicks(0);
                c.getPersistentDataContainer().set(this.creeperKey, PersistentDataType.STRING, (Object)holder.getUniqueId().toString());
            });
            creeper.ignite();
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onCreeperExplode(EntityExplodeEvent event) {
        Creeper creeper;
        Entity entity = event.getEntity();
        if (entity instanceof Creeper && (creeper = (Creeper)entity).getPersistentDataContainer().has(this.creeperKey, PersistentDataType.STRING)) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onCreeperDamage(EntityDamageByEntityEvent event) {
        Entity entity = event.getDamager();
        if (!(entity instanceof Creeper)) {
            return;
        }
        Creeper creeper = (Creeper)entity;
        String owner = (String)creeper.getPersistentDataContainer().get(this.creeperKey, PersistentDataType.STRING);
        if (owner == null) {
            return;
        }
        if (event.getEntity().getUniqueId().toString().equals(owner)) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamage() > 6.0) {
            event.setDamage(6.0);
        }
    }

    private void tnt(Player holder) {
        World world = holder.getWorld();
        Location center = holder.getLocation();
        double phase = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2);
        for (int i = 0; i < 5; ++i) {
            double angle = phase + (double)i * 1.2566370614359172;
            Location spot = new Location(world, center.getX() + Math.cos(angle) * 3.0, center.getY() + 0.5, center.getZ() + Math.sin(angle) * 3.0, 0.0f, 0.0f);
            TNTPrimed tnt = (TNTPrimed)world.spawn(spot, TNTPrimed.class);
            tnt.setSource((Entity)holder);
            tnt.setFuseTicks(10);
            tnt.setYield(2.5f);
            tnt.setIsIncendiary(false);
            tnt.getPersistentDataContainer().set(this.tntKey, PersistentDataType.BYTE, (Object)1);
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onDamage(EntityDamageByEntityEvent event) {
        TNTPrimed tnt;
        Entity entity = event.getDamager();
        if (entity instanceof TNTPrimed && (tnt = (TNTPrimed)entity).getPersistentDataContainer().has(this.tntKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onExplode(EntityExplodeEvent event) {
        TNTPrimed tnt;
        Entity entity = event.getEntity();
        if (!(entity instanceof TNTPrimed) || !(tnt = (TNTPrimed)entity).getPersistentDataContainer().has(this.tntKey, PersistentDataType.BYTE)) {
            return;
        }
        event.blockList().clear();
        Entity owner = tnt.getSource();
        Location center = tnt.getLocation();
        for (Entity entity2 : tnt.getNearbyEntities(5.0, 5.0, 5.0)) {
            if (!(entity2 instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity)entity2;
            if (entity2 instanceof ArmorStand || owner != null && living.getUniqueId().equals(owner.getUniqueId()) || living.getLocation().distanceSquared(center) > 25.0) continue;
            living.setNoDamageTicks(0);
            if (owner != null) {
                living.damage(5.0, owner);
                continue;
            }
            living.damage(5.0);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        TNTPrimed tnt;
        Entity entity = event.getRemover();
        if (entity instanceof TNTPrimed && (tnt = (TNTPrimed)entity).getPersistentDataContainer().has(this.tntKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }

    private void beam(Player holder) {
        World world = holder.getWorld();
        Location eye = holder.getEyeLocation();
        Vector look = eye.getDirection();
        double length = 45.0;
        Block block = holder.getTargetBlockExact(45);
        if (block != null) {
            Location spot = block.getLocation();
            double dx = spot.getX() + 0.5 - eye.getX();
            double dy = spot.getY() + 0.5 - eye.getY();
            double dz = spot.getZ() + 0.5 - eye.getZ();
            length = Math.min(length, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        world.playSound(eye, Sound.ENTITY_WARDEN_SONIC_BOOM, 3.0f, 1.0f);
        for (double step = 1.0; step <= length; step += 1.0) {
            Location spot = new Location(world, eye.getX() + look.getX() * step, eye.getY() + look.getY() * step, eye.getZ() + look.getZ() * step, 0.0f, 0.0f);
            world.spawnParticle(Particle.SONIC_BOOM, spot, 1, 0.0, 0.0, 0.0, 0.0);
        }
        for (Entity entity : holder.getNearbyEntities(45.0, 45.0, 45.0)) {
            double pz;
            double py;
            double px;
            LivingEntity living;
            if (!(entity instanceof LivingEntity) || (living = (LivingEntity)entity).getUniqueId().equals(holder.getUniqueId())) continue;
            Location at = living.getLocation();
            double vx = at.getX() - eye.getX();
            double vy = at.getY() + 0.9 - eye.getY();
            double vz = at.getZ() - eye.getZ();
            double along = vx * look.getX() + vy * look.getY() + vz * look.getZ();
            if (along < 0.0 || along > length || (px = vx - look.getX() * along) * px + (py = vy - look.getY() * along) * py + (pz = vz - look.getZ() * along) * pz > 2.25) continue;
            TrueDamage.deal(living, 4.0, (Entity)holder);
        }
    }
}

