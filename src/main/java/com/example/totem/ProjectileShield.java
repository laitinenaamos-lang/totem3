package com.example.totem;

import com.example.totem.TotemItem;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

public final class ProjectileShield
implements Runnable,
Listener {
    public static final double RADIUS = 4.0;
    public static final double RADIUS_SQUARED = 16.0;
    public static final double SCAN_RADIUS = 12.0;
    public static final double BODY_CENTER = 0.9;
    public static final double SLOW_FALL = 0.02;
    private final TotemItem totem;

    public ProjectileShield(TotemItem totem) {
        this.totem = totem;
    }

    @Override
    public void run() {
        for (Player holder : Bukkit.getOnlinePlayers()) {
            if (!this.totem.isHolding(holder)) continue;
            Location at = holder.getLocation();
            double cx = at.getX();
            double cy = at.getY() + 0.9;
            double cz = at.getZ();
            for (Entity entity : holder.getNearbyEntities(12.0, 12.0, 12.0)) {
                Projectile projectile;
                if (!(entity instanceof Projectile) || !this.isAffected(projectile = (Projectile)entity) || this.isOwnProjectile(projectile, holder)) continue;
                this.capture(projectile, cx, cy, cz);
            }
        }
    }

    private void capture(Projectile projectile, double cx, double cy, double cz) {
        double vz;
        double vy;
        double pz;
        double py;
        Location loc = projectile.getLocation();
        Vector velocity = projectile.getVelocity();
        double px = loc.getX() - cx;
        if (px * px + (py = loc.getY() - cy) * py + (pz = loc.getZ() - cz) * pz <= 16.0) {
            this.hold(projectile);
            return;
        }
        double vx = velocity.getX();
        double a = vx * vx + (vy = velocity.getY()) * vy + (vz = velocity.getZ()) * vz;
        if (a < 1.0E-9) {
            return;
        }
        double b = 2.0 * (vx * px + vy * py + vz * pz);
        double c = px * px + py * py + pz * pz - 16.0;
        double discriminant = b * b - 4.0 * a * c;
        if (discriminant < 0.0) {
            return;
        }
        double t = (-b - Math.sqrt(discriminant)) / (2.0 * a);
        if (t < 0.0 || t > 1.0) {
            return;
        }
        double entry = Math.min(1.0, t + 0.02);
        projectile.teleport(new Location(loc.getWorld(), loc.getX() + vx * entry, loc.getY() + vy * entry, loc.getZ() + vz * entry, loc.getYaw(), loc.getPitch()));
        this.hold(projectile);
    }

    @EventHandler(ignoreCancelled=true)
    public void onLaunch(ProjectileLaunchEvent event) {
        Projectile projectile;
        Projectile projectile2 = event.getEntity();
        if (!(projectile2 instanceof Projectile) || !this.isAffected(projectile = projectile2)) {
            return;
        }
        Location loc = projectile.getLocation();
        for (Player holder : Bukkit.getOnlinePlayers()) {
            if (!this.insideField(holder, loc) || this.isOwnProjectile(projectile, holder)) continue;
            this.hold(projectile);
            return;
        }
    }

    private void hold(Projectile projectile) {
        projectile.setVelocity(new Vector(0.0, -0.02, 0.0));
    }

    private boolean insideField(Player holder, Location loc) {
        double dz;
        double dy;
        if (!this.totem.isHolding(holder)) {
            return false;
        }
        Location at = holder.getLocation();
        double dx = loc.getX() - at.getX();
        return dx * dx + (dy = loc.getY() - (at.getY() + 0.9)) * dy + (dz = loc.getZ() - at.getZ()) * dz <= 16.0;
    }

    private boolean isOwnProjectile(Projectile projectile, Player holder) {
        Player p;
        ProjectileSource shooter = projectile.getShooter();
        return shooter instanceof Player && (p = (Player)shooter).getUniqueId().equals(holder.getUniqueId());
    }

    private boolean isAffected(Projectile projectile) {
        return !(projectile instanceof FishHook) && !(projectile instanceof Firework);
    }
}

