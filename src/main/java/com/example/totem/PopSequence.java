package com.example.totem;

import com.example.totem.TrueDamage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class PopSequence
implements Listener {
    public static final int COUNT = 9;
    public static final double HEIGHT = 1.3;
    public static final int ORBIT_TICKS = 120;
    public static final double ORBIT_RADIUS = 6.0;
    public static final double ORBIT_DEGREES_PER_TICK = 10.0;
    public static final int EXPAND_TICKS = 10;
    public static final double OUT_SPEED = 0.75;
    public static final double[] RING_RADII = new double[]{6.0, 24.0, 42.0, 60.0};
    public static final double FINAL_SPIN_DEGREES_PER_TICK = 1.0;
    public static final double SPLIT_SCALE = 0.6666666666666666;
    public static final double HIT_RADIUS = 1.2;
    public static final double OUT_DAMAGE = 2.0;
    public static final double OUT_KNOCKBACK = 3.0;
    public static final int SLOW_TICKS = 60;
    public static final int SLOW_AMPLIFIER = 1;
    public static final double LIFT_BASE = 15.0;
    public static final double LIFT_STEP = 5.0;
    public static final double CAPTURE_Y_RANGE = 5.0;
    public static final double RISE_SPEED = 1.0;
    public static final double FADE_BLOCKS = 5.0;
    public static final double ARRIVE_EPS = 0.2;
    public static final int STOP_TIMEOUT_TICKS = 100;
    public static final int FLOAT_TICKS = 40;
    public static final int WINDUP_TICKS = 4;
    public static final double WINDUP_SPEED = 1.2;
    public static final double SLAM_SPEED = 4.25;
    public static final int SLAM_TIMEOUT_TICKS = 100;
    public static final double SLAM_MIN_HEIGHT = 5.0;
    public static final double SLAM_MIN_FALL = 5.0;
    public static final double SLAM_DAMAGE = 12.0;
    public static final int WEAKNESS_AMPLIFIER = 0;
    public static final double RETURN_SPEED = 1.5;
    public static final double TOTEM_FALL_BLOCKS = 8.0;
    public static final double TOTEM_FALL_SPEED = 0.5;
    public static final double RETURN_ARRIVE = 1.0;
    public static final int RETURN_MAX_TICKS = 400;
    public static final double RETURN_DAMAGE = 4.0;
    public static final double NEAR_DISTANCE = 12.0;
    public static final double NEAR_DAMAGE = 5.0;
    public static final int CURVE_TICKS = 25;
    public static final double CURVE_FRONT = 3.0;
    public static final double CURVE_HEIGHT = 3.0;
    public static final double CURVE_PULL = 0.15;
    public static final double CURVE_ESCAPE = 8.0;
    public static final int PEARL_EXTRA_TICKS = 200;
    public static final double PEARL_ORBIT_RADIUS = 3.0;
    public static final double PEARL_SPIN_DEGREES_PER_TICK = 6.0;
    public static final double SOUND_RANGE = 30.0;
    public static final int BURST_TICKS = 10;
    public static final Color PURPLE = Color.fromRGB((int)165, (int)70, (int)255);
    public static final Color DARK_PURPLE = Color.fromRGB((int)110, (int)40, (int)190);
    public static final double AMBIENT_EXTRA_HEIGHT = 10.0;
    public static final double AMBIENT_RANGE = 16.0;
    public static final int AMBIENT_PER_PLAYER_PER_TICK = 6;
    public static final List<Color> COLORS = List.of(Color.fromRGB((int)255, (int)50, (int)50), Color.fromRGB((int)255, (int)150, (int)30), Color.fromRGB((int)255, (int)235, (int)60), Color.fromRGB((int)150, (int)255, (int)50), Color.fromRGB((int)40, (int)220, (int)100), Color.fromRGB((int)50, (int)230, (int)235), Color.fromRGB((int)60, (int)110, (int)255), Color.fromRGB((int)165, (int)70, (int)255), Color.fromRGB((int)255, (int)90, (int)200));
    private final JavaPlugin plugin;
    private final NamespacedKey vindicatorKey;
    private final NamespacedKey evokerKey;
    private final NamespacedKey creeperKey;
    private final ArrayList<Volley> active = new ArrayList();
    private final Set<UUID> fieldPearls = new HashSet<UUID>();
    private final Map<UUID, BukkitTask> curves = new HashMap<UUID, BukkitTask>();
    private final PearlVault vault;

    public PopSequence(JavaPlugin plugin, PearlVault vault) {
        this.plugin = plugin;
        this.vault = vault;
        this.vindicatorKey = new NamespacedKey((Plugin)plugin, "vindicator_owner");
        this.evokerKey = new NamespacedKey((Plugin)plugin, "evoker_owner");
        this.creeperKey = new NamespacedKey((Plugin)plugin, "popblast_creeper");
    }

    public void start(Player holder) {
        Volley volley = new Volley(holder);
        this.active.add(volley);
        volley.task = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, (Runnable)volley, 1L, 1L);
    }

    public void shutdown() {
        for (Volley volley : new ArrayList<Volley>(this.active)) {
            volley.finish();
        }
        for (BukkitTask curve : this.curves.values()) {
            curve.cancel();
        }
        this.curves.clear();
        this.fieldPearls.clear();
    }

    @EventHandler
    public void onPearlHit(ProjectileHitEvent event) {
        EnderPearl pearl;
        Projectile projectile = event.getEntity();
        if (!(projectile instanceof EnderPearl) || !this.fieldPearls.remove((pearl = (EnderPearl)projectile).getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        final Location at = pearl.getLocation();
        pearl.remove();
        final World world = at.getWorld();
        new BukkitRunnable(){
            private int t;

            public void run() {
                if (this.t >= 30) {
                    this.cancel();
                    return;
                }
                int count = Math.max(1, 12 - this.t * 12 / 30);
                world.spawnParticle(Particle.DUST, at, count, 0.5, 0.5, 0.5, 0.0, (Object)new Particle.DustOptions(PURPLE, 1.2f), true);
                ++this.t;
            }
        }.runTaskTimer((Plugin)this.plugin, 0L, 1L);
    }

    private void startCurve(final Player player, final Location target) {
        BukkitTask old = this.curves.remove(player.getUniqueId());
        if (old != null) {
            old.cancel();
        }
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 45, 0, false, false, true));
        final Location start = player.getLocation().clone();
        final BukkitTask[] self = new BukkitTask[1];
        Runnable run = new Runnable(){
            private int n;
            private double lastX;
            private double lastZ;
            {
                this.lastX = start.getX();
                this.lastZ = start.getZ();
            }

            private double[] ideal(double t) {
                return new double[]{start.getX() + (target.getX() - start.getX()) * t, start.getY() + (target.getY() - start.getY()) * t + 12.0 * t * (1.0 - t), start.getZ() + (target.getZ() - start.getZ()) * t};
            }

            @Override
            public void run() {
                Location cur = player.getLocation();
                if (!player.isOnline() || player.isDead() || this.n >= 25 || this.n > 5 && player.isOnGround()) {
                    this.stop();
                    return;
                }
                double[] next = this.ideal((double)(this.n + 1) / 25.0);
                double[] prev = this.ideal((double)this.n / 25.0);
                double ex = next[0] - cur.getX();
                double ez = next[2] - cur.getZ();
                if (this.n > 3 && Math.sqrt(ex * ex + ez * ez) > 8.0) {
                    this.stop();
                    return;
                }
                double alpha = this.n < 2 ? 1.0 : 0.15;
                double mx = (cur.getX() - this.lastX) * 0.91;
                double mz = (cur.getZ() - this.lastZ) * 0.91;
                double px = next[0] - prev[0] + ex * 0.3;
                double pz = next[2] - prev[2] + ez * 0.3;
                double vx = mx * (1.0 - alpha) + px * alpha;
                double vz = mz * (1.0 - alpha) + pz * alpha;
                double vy = Math.max(-3.0, Math.min(3.0, next[1] - cur.getY()));
                this.lastX = cur.getX();
                this.lastZ = cur.getZ();
                player.setVelocity(new Vector(vx, vy, vz));
                ++this.n;
            }

            private void stop() {
                if (self[0] != null) {
                    self[0].cancel();
                    PopSequence.this.curves.remove(player.getUniqueId(), self[0]);
                }
            }
        };
        self[0] = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, run, 0L, 1L);
        this.curves.put(player.getUniqueId(), self[0]);
    }

    @EventHandler(ignoreCancelled=true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null || this.active.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        Location from = event.getFrom();
        if (from.getX() == to.getX() && from.getZ() == to.getZ()) {
            return;
        }
        for (Volley volley : this.active) {
            Held h = volley.held.get(player.getUniqueId());
            if (h == null || !PopSequence.airborne(h)) continue;
            Location fixed = to.clone();
            fixed.setX(from.getX());
            fixed.setZ(from.getZ());
            event.setTo(fixed);
            return;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        for (Volley volley : this.active) {
            Held h = volley.held.remove(event.getPlayer().getUniqueId());
            if (h == null) continue;
            PopSequence.clearWeakness(h);
        }
    }

    /** True while the player is held airborne inside a totem pop's gravity wave. */
    public boolean isTrapped(UUID id) {
        for (Volley volley : this.active) {
            Held h = volley.held.get(id);
            if (h == null || !PopSequence.airborne(h)) continue;
            return true;
        }
        return false;
    }

    private static boolean airborne(Held h) {
        return h.entity instanceof Player && (h.phase == HeldPhase.RISE || h.phase == HeldPhase.HOVER || h.phase == HeldPhase.SLAM);
    }

    private static void applyWeakness(Held h) {
        Player p;
        Entity entity = h.entity;
        if (entity instanceof Player && (p = (Player)entity).isOnline()) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0, false, true, true));
            h.weak = true;
        }
    }

    private static void clearWeakness(Held h) {
        Entity entity;
        if (h.weak && (entity = h.entity) instanceof Player) {
            Player p = (Player)entity;
            p.removePotionEffect(PotionEffectType.WEAKNESS);
        }
        h.weak = false;
    }

    @EventHandler(ignoreCancelled=true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) {
            return;
        }
        for (Volley volley : this.active) {
            if (!volley.frozen || !volley.inField(event.getFrom())) continue;
            event.setCancelled(true);
            return;
        }
    }

    private static ItemDisplay spawnDisplay(Location at, Color color) {
        ItemDisplay display = (ItemDisplay)at.getWorld().spawn(at, ItemDisplay.class);
        display.setItemStack(new ItemStack(Material.TOTEM_OF_UNDYING));
        display.setGlowing(true);
        display.setGlowColorOverride(color);
        display.setBillboard(Display.Billboard.CENTER);
        display.setTeleportDuration(2);
        display.setPersistent(false);
        return display;
    }

    private static void applyScale(ItemDisplay display, double scale) {
        float s = (float)scale;
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(10);
        display.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
    }

    private static void shove(LivingEntity entity, Vector direction, double distance) {
        if (distance <= 0.0 || direction.lengthSquared() < 1.0E-9) {
            return;
        }
        Vector dir = direction.clone().normalize();
        Location base = entity.getLocation();
        World world = base.getWorld();
        Location center = base.clone().add(0.0, entity.getHeight() / 2.0, 0.0);
        double allowed = distance;
        RayTraceResult hit = world.rayTraceBlocks(center, dir, distance + 0.6, FluidCollisionMode.NEVER, true);
        if (hit != null) {
            allowed = Math.max(0.0, Math.min(distance, hit.getHitPosition().distance(center.toVector()) - 0.6));
        }
        int blocksHigh = (int)Math.ceil(entity.getHeight());
        for (double step = allowed; step > 0.1; step -= 0.5) {
            Location dest = base.clone().add(dir.clone().multiply(step));
            boolean fits = true;
            for (int i = 0; i < blocksHigh; ++i) {
                if (dest.clone().add(0.0, (double)i, 0.0).getBlock().isPassable()) continue;
                fits = false;
                break;
            }
            if (!fits) continue;
            if (entity.isInsideVehicle()) {
                entity.leaveVehicle();
            }
            entity.teleport(dest);
            return;
        }
    }

    private final class Volley
    implements Runnable {
        private final Player holder;
        private final World world;
        private final double popY;
        private final List<Totem> totems = new ArrayList<Totem>();
        private final Set<UUID> hitGoing = new HashSet<UUID>();
        private final Set<UUID> hitReturning = new HashSet<UUID>();
        private final Map<UUID, Held> held = new LinkedHashMap<UUID, Held>();
        private BukkitTask task;
        private Location origin;
        private Stage stage = Stage.ORBIT;
        private int tick;
        private int orbitTicks;
        private int nextRing;
        private int finalStart;
        private int floatEnd;
        private int pearlsEnd;
        private double radius = 6.0;
        private double pearlSpin;
        private boolean frozen;
        private boolean slamBegun;
        private boolean markerOn;
        private boolean finished;

        Volley(Player holder) {
            this.holder = holder;
            this.world = holder.getWorld();
            this.popY = holder.getLocation().getY();
            Location start = holder.getLocation().add(0.0, 1.3, 0.0);
            for (int i = 0; i < 9; ++i) {
                Color color = COLORS.get(i % COLORS.size());
                this.totems.add(new Totem(PopSequence.this, color, PopSequence.spawnDisplay(start, color), start.clone()));
            }
        }

        boolean inField(Location at) {
            double max;
            double dz;
            if (this.origin == null || at.getWorld() != this.world) {
                return false;
            }
            double dx = at.getX() - this.origin.getX();
            return dx * dx + (dz = at.getZ() - this.origin.getZ()) * dz <= (max = RING_RADII[RING_RADII.length - 1] + 0.5) * max;
        }

        @Override
        public void run() {
            if (this.finished) {
                return;
            }
            ++this.tick;
            if (!this.holder.isOnline() || this.holder.isDead() || this.holder.getWorld() != this.world) {
                this.finish();
                return;
            }
            this.pearlScan();
            switch (this.stage.ordinal()) {
                case 0: {
                    this.orbitStep();
                    break;
                }
                case 1: {
                    this.flyStep();
                    break;
                }
                case 2: {
                    this.finalStep();
                    break;
                }
                case 3: {
                    this.slamStep();
                    break;
                }
                case 4: {
                    this.returnStep();
                    break;
                }
                case 5: {
                    this.pearlsStep();
                }
            }
            if (this.finished || this.origin == null) {
                return;
            }
            this.heldStep();
            this.markerStep();
            this.ambientStep();
        }

        /** Enemy pearls inside the field fly straight to the holder and are stored in his pearl vault. */
        private void pearlScan() {
            Location c = this.origin != null ? this.origin : this.holder.getLocation();
            double r = this.radius;
            BoundingBox box = new BoundingBox(c.getX() - r, this.popY - 64.0, c.getZ() - r, c.getX() + r, this.popY + 64.0, c.getZ() + r);
            for (Entity e : this.world.getNearbyEntities(box)) {
                double dz;
                double dx;
                if (!(e instanceof EnderPearl)) continue;
                EnderPearl pearl = (EnderPearl)e;
                ProjectileSource shooter = pearl.getShooter();
                if (!(shooter instanceof Player)) continue;
                Player thrower = (Player)shooter;
                if (thrower.getUniqueId().equals(this.holder.getUniqueId()) || (dx = pearl.getLocation().getX() - c.getX()) * dx + (dz = pearl.getLocation().getZ() - c.getZ()) * dz > r * r) continue;
                PopSequence.this.vault.capture(this.holder, pearl, thrower);
            }
        }

        private void orbitStep() {
            ++this.orbitTicks;
            Location centre = this.holder.getLocation();
            double r = 6.0 * Math.min(1.0, (double)this.orbitTicks / 10.0);
            for (int i = 0; i < this.totems.size(); ++i) {
                Totem t = this.totems.get(i);
                double angle = Math.toRadians((double)this.orbitTicks * 10.0 + (double)i * 40.0);
                t.pos.setX(centre.getX() + Math.sin(angle) * r);
                t.pos.setY(centre.getY() + 1.3);
                t.pos.setZ(centre.getZ() - Math.cos(angle) * r);
                t.sync();
            }
            if (this.orbitTicks >= 120) {
                this.origin = this.holder.getLocation().add(0.0, 1.3, 0.0);
                for (Totem t : this.totems) {
                    t.angle = Math.atan2(t.pos.getZ() - this.origin.getZ(), t.pos.getX() - this.origin.getX());
                }
                this.radius = 6.0;
                this.stage = Stage.FLY;
                this.nextRing = 1;
                this.ringEvent(1);
            }
        }

        private void place(Totem t) {
            t.pos.setX(this.origin.getX() + Math.cos(t.angle) * this.radius);
            t.pos.setY(this.origin.getY());
            t.pos.setZ(this.origin.getZ() + Math.sin(t.angle) * this.radius);
        }

        private void flyStep() {
            double target = RING_RADII[this.nextRing];
            double newRadius = Math.min(target, this.radius + 0.75);
            List<LivingEntity> targets = this.hitCandidates();
            for (Totem t : this.totems) {
                Location from = t.pos.clone();
                this.radius = newRadius;
                this.place(t);
                this.radius = newRadius;
                this.sweep(from, t.pos, t.angle, targets);
                t.sync();
            }
            this.radius = newRadius;
            if (this.radius >= target - 1.0E-6) {
                int ring = this.nextRing + 1;
                ++this.nextRing;
                this.ringEvent(ring);
                if (ring >= RING_RADII.length) {
                    this.stage = Stage.FINAL;
                    this.finalStart = this.tick;
                    this.markerOn = true;
                }
            }
        }

        private List<LivingEntity> hitCandidates() {
            double r = RING_RADII[RING_RADII.length - 1] + 4.0;
            BoundingBox box = new BoundingBox(this.origin.getX() - r, this.popY - 6.0, this.origin.getZ() - r, this.origin.getX() + r, this.popY + 8.0, this.origin.getZ() + r);
            ArrayList<LivingEntity> out = new ArrayList<LivingEntity>();
            for (Entity e : this.world.getNearbyEntities(box)) {
                LivingEntity le;
                if (!(e instanceof LivingEntity) || !this.eligibleLiving(le = (LivingEntity)e) || this.held.containsKey(le.getUniqueId()) || this.hitGoing.contains(le.getUniqueId())) continue;
                out.add(le);
            }
            return out;
        }

        private void sweep(Location from, Location to, double angle, List<LivingEntity> targets) {
            if (targets.isEmpty()) {
                return;
            }
            BoundingBox seg = BoundingBox.of((Location)from, (Location)to).expand(1.2);
            Vector dir = new Vector(Math.cos(angle), 0.0, Math.sin(angle));
            for (LivingEntity target : targets) {
                if (this.hitGoing.contains(target.getUniqueId()) || !seg.overlaps(target.getBoundingBox())) continue;
                this.hitGoing.add(target.getUniqueId());
                boolean near = target instanceof Player && target.getLocation().distance(this.holder.getLocation()) < 12.0;
                if (!TrueDamage.deal(target, near ? 5.0 : 2.0, (Entity)this.holder) || target.isDead()) continue;
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, true, true));
                if (near) continue;
                PopSequence.shove(target, dir, 3.0);
            }
        }

        private void split() {
            double half = Math.toRadians(360.0 / (double)this.totems.size() / 4.0);
            ArrayList<Totem> born = new ArrayList<Totem>();
            for (Totem t : new ArrayList<Totem>(this.totems)) {
                double base = t.angle;
                t.scale *= 0.6666666666666666;
                t.angle = base - half;
                Totem twin = new Totem(PopSequence.this, t.color, PopSequence.spawnDisplay(t.pos, t.color), t.pos.clone());
                twin.scale = t.scale;
                twin.angle = base + half;
                PopSequence.applyScale(t.display, t.scale);
                PopSequence.applyScale(twin.display, twin.scale);
                this.place(t);
                this.place(twin);
                t.sync();
                twin.sync();
                born.add(twin);
            }
            this.totems.addAll(born);
        }

        private void ringEvent(int ring) {
            double r = RING_RADII[ring - 1];
            this.capture(ring, r);
            this.burst(ring, r);
            this.ringSound(r);
            if (ring < RING_RADII.length) {
                this.split();
            }
        }

        private double liftHeight(int ring) {
            return 15.0 + 5.0 * (double)ring;
        }

        private void capture(int ring, double r) {
            double lift = this.liftHeight(ring);
            BoundingBox box = new BoundingBox(this.origin.getX() - r, this.popY - 5.0 - 2.0, this.origin.getZ() - r, this.origin.getX() + r, this.popY + 5.0 + 3.0, this.origin.getZ() + r);
            for (Entity e : this.world.getNearbyEntities(box)) {
                double dz;
                Location l;
                double dx;
                if (this.held.containsKey(e.getUniqueId()) || !this.capturable(e) || (dx = (l = e.getLocation()).getX() - this.origin.getX()) * dx + (dz = l.getZ() - this.origin.getZ()) * dz > r * r || Math.abs(l.getY() - this.popY) > 5.0) continue;
                Held h = this.addHeld(e);
                h.apexY = l.getY() + lift;
            }
        }

        private Held addHeld(Entity e) {
            Held h = new Held(PopSequence.this, e);
            if (h.pearl) {
                PopSequence.this.fieldPearls.add(e.getUniqueId());
            }
            if (!(e instanceof Player)) {
                e.setGravity(false);
            }
            if (h.living) {
                this.slowFall((LivingEntity)e, 60);
            }
            PopSequence.applyWeakness(h);
            this.held.put(e.getUniqueId(), h);
            return h;
        }

        private void slowFall(LivingEntity e, int ticks) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, ticks, 0, false, false, true));
        }

        private boolean capturable(Entity e) {
            if (e instanceof LivingEntity) {
                LivingEntity le = (LivingEntity)e;
                return this.eligibleLiving(le);
            }
            return this.eligibleObject(e);
        }

        private boolean eligibleLiving(LivingEntity e) {
            Player p;
            GameMode mode;
            if (e.isDead() || e instanceof ArmorStand || e.getUniqueId().equals(this.holder.getUniqueId())) {
                return false;
            }
            if (e instanceof Player && (mode = (p = (Player)e).getGameMode()) != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
                return false;
            }
            PersistentDataContainer pdc = e.getPersistentDataContainer();
            String owner = (String)pdc.get(PopSequence.this.vindicatorKey, PersistentDataType.STRING);
            if (owner != null && owner.equals(this.holder.getUniqueId().toString())) {
                return false;
            }
            String evokerOwner = (String)pdc.get(PopSequence.this.evokerKey, PersistentDataType.STRING);
            if (evokerOwner != null && evokerOwner.equals(this.holder.getUniqueId().toString())) {
                return false;
            }
            return !pdc.has(PopSequence.this.creeperKey, PersistentDataType.STRING);
        }

        private boolean eligibleObject(Entity e) {
            if (e instanceof Item) {
                return true;
            }
            if (e instanceof Projectile) {
                Player s;
                Projectile p = (Projectile)e;
                if (p instanceof EnderPearl || p instanceof FishHook || p instanceof Firework) {
                    return false;
                }
                ProjectileSource shooter = p.getShooter();
                return !(shooter instanceof Player && (s = (Player)shooter).getUniqueId().equals(this.holder.getUniqueId()));
            }
            return false;
        }

        private void ringSound(double r) {
            for (Player p : this.world.getPlayers()) {
                double dz;
                Location pl = p.getLocation();
                double dx = pl.getX() - this.origin.getX();
                double d = Math.sqrt(dx * dx + (dz = pl.getZ() - this.origin.getZ()) * dz);
                double ux = d < 1.0E-6 ? 1.0 : dx / d;
                double uz = d < 1.0E-6 ? 0.0 : dz / d;
                Location point = new Location(this.world, this.origin.getX() + ux * r, this.popY + 1.0, this.origin.getZ() + uz * r);
                if (pl.distance(point) <= 30.0) {
                    p.playSound(point, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.9f);
                    continue;
                }
                if (!p.getUniqueId().equals(this.holder.getUniqueId())) continue;
                p.playSound(pl, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.9f);
            }
        }

        private void burst(int ring, final double r) {
            final int points = Math.min(120, Math.max(24, (int)(Math.PI * 2 * r / 1.6)));
            final double floorY = this.popY + 0.1;
            final double topY = this.popY + this.liftHeight(ring);
            final boolean last = ring == RING_RADII.length;
            new BukkitRunnable(){
                private int t;

                public void run() {
                    if (Volley.this.finished || this.t > 10) {
                        this.cancel();
                        return;
                    }
                    double progress = (double)this.t / 10.0;
                    int count = (int)Math.round(3.0 * (1.0 - progress));
                    if (count > 0) {
                        Particle.DustOptions dust = new Particle.DustOptions(PURPLE, (float)(1.8 - 0.9 * progress));
                        double rise = (double)this.t * 0.8;
                        for (int i = 0; i < points; ++i) {
                            double a = Math.PI * 2 * (double)i / (double)points;
                            double x = Volley.this.origin.getX() + Math.cos(a) * r;
                            double z = Volley.this.origin.getZ() + Math.sin(a) * r;
                            Volley.this.world.spawnParticle(Particle.DUST, x, floorY + rise, z, count, 0.25, 0.15, 0.25, 0.0, (Object)dust, true);
                            if (last) continue;
                            Volley.this.world.spawnParticle(Particle.DUST, x, topY - rise, z, count, 0.25, 0.15, 0.25, 0.0, (Object)dust, true);
                        }
                    }
                    ++this.t;
                }
            }.runTaskTimer((Plugin)PopSequence.this.plugin, 0L, 1L);
        }

        private void markerStep() {
            if (!this.markerOn || this.tick % 4 != 0) {
                return;
            }
            double r = RING_RADII[RING_RADII.length - 1];
            double y = this.popY + this.liftHeight(RING_RADII.length);
            Particle.DustOptions dust = new Particle.DustOptions(PURPLE, 1.6f);
            for (int i = 0; i < 120; ++i) {
                double a = Math.PI * 2 * (double)i / 120.0;
                this.world.spawnParticle(Particle.DUST, this.origin.getX() + Math.cos(a) * r, y, this.origin.getZ() + Math.sin(a) * r, 1, 0.2, 0.2, 0.2, 0.0, (Object)dust, true);
            }
        }

        private void ambientStep() {
            double top = this.popY + this.liftHeight(RING_RADII.length) + 10.0;
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            for (Player viewer : this.world.getPlayers()) {
                double highY;
                Location vl = viewer.getLocation();
                double lowY = Math.max(this.popY, vl.getY() - 16.0);
                if (lowY >= (highY = Math.min(top, vl.getY() + 16.0))) continue;
                for (int i = 0; i < 6; ++i) {
                    double dz;
                    double x = vl.getX() + rnd.nextDouble(-16.0, 16.0);
                    double z = vl.getZ() + rnd.nextDouble(-16.0, 16.0);
                    double dx = x - this.origin.getX();
                    if (dx * dx + (dz = z - this.origin.getZ()) * dz > this.radius * this.radius) continue;
                    double y = rnd.nextDouble(lowY, highY);
                    Color color = rnd.nextBoolean() ? PURPLE : DARK_PURPLE;
                    viewer.spawnParticle(Particle.DUST, x, y, z, 1, 0.0, 0.0, 0.0, 0.0, (Object)new Particle.DustOptions(color, 1.0f));
                }
            }
        }

        private void finalStep() {
            double spin = Math.toRadians(1.0);
            for (Totem t : this.totems) {
                t.angle += spin;
                this.place(t);
                t.sync();
            }
            if (!this.frozen) {
                boolean settled;
                boolean bl = settled = this.tick - this.finalStart >= 5 && this.held.values().stream().noneMatch(h -> h.phase == HeldPhase.RISE);
                if (settled || this.tick - this.finalStart >= 100) {
                    this.frozen = true;
                    this.floatEnd = this.tick + 40;
                    for (Held h2 : this.held.values()) {
                        if (h2.phase == HeldPhase.RISE) {
                            h2.phase = HeldPhase.HOVER;
                        }
                        h2.entity.setVelocity(new Vector(0, 0, 0));
                    }
                }
            } else {
                this.freezeNewObjects();
                if (this.tick >= this.floatEnd) {
                    this.beginSlam();
                }
            }
        }

        private void freezeNewObjects() {
            double r = RING_RADII[RING_RADII.length - 1];
            BoundingBox box = new BoundingBox(this.origin.getX() - r, this.popY - 5.0, this.origin.getZ() - r, this.origin.getX() + r, this.popY + this.liftHeight(RING_RADII.length) + 25.0, this.origin.getZ() + r);
            for (Entity e : this.world.getNearbyEntities(box)) {
                double dz;
                Location l;
                double dx;
                if (this.held.containsKey(e.getUniqueId()) || !this.eligibleObject(e) || (dx = (l = e.getLocation()).getX() - this.origin.getX()) * dx + (dz = l.getZ() - this.origin.getZ()) * dz > r * r) continue;
                Held h = this.addHeld(e);
                h.phase = h.pearl && this.slamBegun ? HeldPhase.PEARL : HeldPhase.HOVER;
                e.setVelocity(new Vector(0, 0, 0));
            }
        }

        private void beginSlam() {
            this.stage = Stage.SLAM;
            this.slamBegun = true;
            for (Held h : new ArrayList<Held>(this.held.values())) {
                if (h.pearl) {
                    h.phase = HeldPhase.PEARL;
                    continue;
                }
                if (h.entity.getLocation().getY() > this.popY + 5.0) {
                    h.phase = HeldPhase.SLAM;
                    h.slamTicks = 0;
                    h.peakY = h.entity.getLocation().getY();
                    PopSequence.clearWeakness(h);
                    continue;
                }
                this.release(h, true);
            }
        }

        private void slamStep() {
            this.spinTotems();
            this.freezeNewObjects();
            if (this.held.values().stream().noneMatch(h -> h.phase == HeldPhase.SLAM)) {
                for (Held h2 : new ArrayList<Held>(this.held.values())) {
                    if (h2.phase != HeldPhase.HOVER) continue;
                    this.release(h2, true);
                }
                this.stage = Stage.RETURN;
            }
        }

        private void spinTotems() {
            double spin = Math.toRadians(1.0);
            for (Totem t : this.totems) {
                if (t.done) continue;
                t.angle += spin;
                this.place(t);
                t.sync();
            }
        }

        private void returnStep() {
            boolean any = false;
            for (Totem t : this.totems) {
                if (t.done) continue;
                any = true;
                t.pos.add(0.0, -0.5, 0.0);
                t.fallen += 0.5;
                ++t.returnTicks;
                if (t.fallen >= 8.0 || t.returnTicks > 400) {
                    t.remove();
                    continue;
                }
                t.sync();
            }
            if (!any) {
                boolean pearls = this.held.values().stream().anyMatch(h -> h.phase == HeldPhase.PEARL);
                if (pearls) {
                    this.stage = Stage.PEARLS;
                    this.pearlsEnd = this.tick + 200;
                } else {
                    this.finish();
                }
            }
        }

        private void sweepReturn(Location from, Location to, List<Player> players) {
            if (players.isEmpty()) {
                return;
            }
            BoundingBox seg = BoundingBox.of((Location)from, (Location)to).expand(1.2);
            for (Player p : players) {
                if (this.hitReturning.contains(p.getUniqueId()) || !seg.overlaps(p.getBoundingBox())) continue;
                this.hitReturning.add(p.getUniqueId());
                boolean near = p.getLocation().distance(this.holder.getLocation()) < 12.0;
                if (!TrueDamage.deal((LivingEntity)p, near ? 5.0 : 4.0, (Entity)this.holder) || p.isDead() || near) continue;
                double yaw = Math.toRadians(this.holder.getLocation().getYaw());
                Location front = this.holder.getLocation().add(-Math.sin(yaw) * 3.0, 0.0, Math.cos(yaw) * 3.0);
                PopSequence.this.startCurve(p, front);
            }
        }

        private void pearlsStep() {
            this.spinTotems();
            if (this.tick >= this.pearlsEnd) {
                for (Held h : new ArrayList<Held>(this.held.values())) {
                    this.release(h, true);
                }
                this.finish();
            }
        }

        private void heldStep() {
            boolean refresh = this.tick % 20 == 0;
            this.pearlSpin += Math.toRadians(6.0);
            ArrayList<Held> list = new ArrayList<Held>(this.held.values());
            int pearlCount = 0;
            for (Held h : list) {
                if (h.phase != HeldPhase.PEARL) continue;
                ++pearlCount;
            }
            int pearlIndex = 0;
            double max = RING_RADII[RING_RADII.length - 1] + 0.5;
            for (Held h : list) {
                double dz;
                double dx;
                LivingEntity le;
                Entity e = h.entity;
                if (!e.isValid() || e instanceof LivingEntity && (le = (LivingEntity)e).isDead()) {
                    this.held.remove(e.getUniqueId());
                    continue;
                }
                Location l = e.getLocation();
                if (h.phase != HeldPhase.PEARL && (dx = l.getX() - this.origin.getX()) * dx + (dz = l.getZ() - this.origin.getZ()) * dz > max * max) {
                    this.release(h, true);
                    continue;
                }
                if (h.living) {
                    e.setFallDistance(0.0f);
                    if (refresh) {
                        this.slowFall((LivingEntity)e, 60);
                        if (h.weak && (h.phase == HeldPhase.RISE || h.phase == HeldPhase.HOVER)) {
                            PopSequence.applyWeakness(h);
                        }
                    }
                }
                switch (h.phase.ordinal()) {
                    case 0: {
                        double[] hv = this.horizontal(h, l);
                        double remaining = h.apexY - l.getY();
                        if (remaining <= 0.2) {
                            h.phase = HeldPhase.HOVER;
                            e.setVelocity(new Vector(hv[0], 0.0, hv[1]));
                            break;
                        }
                        double v = remaining >= 5.0 ? 1.0 : Math.max(0.05, 1.0 * remaining / 5.0);
                        e.setVelocity(new Vector(hv[0], Math.min(v, remaining), hv[1]));
                        break;
                    }
                    case 1: {
                        double[] hv = this.horizontal(h, l);
                        if (this.frozen && !h.living) {
                            e.setVelocity(new Vector(0, 0, 0));
                            break;
                        }
                        e.setVelocity(new Vector(hv[0], 0.0, hv[1]));
                        break;
                    }
                    case 2: {
                        this.horizontal(h, l);
                        h.peakY = Math.max(h.peakY, l.getY());
                        ++h.slamTicks;
                        if (h.slamTicks <= 4) {
                            e.setVelocity(new Vector(0.0, 1.2, 0.0));
                            break;
                        }
                        e.setVelocity(new Vector(0.0, -4.25, 0.0));
                        if (h.slamTicks <= 6 || !this.landed(e) && h.slamTicks <= 100) break;
                        if (e instanceof LivingEntity) {
                            LivingEntity le2 = (LivingEntity)e;
                            if (h.peakY - e.getLocation().getY() > 5.0) {
                                TrueDamage.deal(le2, 12.0, (Entity)this.holder);
                            }
                        }
                        this.release(h, false);
                        break;
                    }
                    case 3: {
                        double angle = this.pearlSpin + Math.PI * 2 * (double)pearlIndex / (double)Math.max(1, pearlCount);
                        ++pearlIndex;
                        Location hl = this.holder.getLocation();
                        e.teleport(new Location(this.world, hl.getX() + Math.cos(angle) * 3.0, hl.getY() + 1.3, hl.getZ() + Math.sin(angle) * 3.0));
                        e.setVelocity(new Vector(0, 0, 0));
                    }
                }
            }
        }

        private double[] horizontal(Held h, Location l) {
            double vz;
            double vx;
            if (h.entity instanceof Player) {
                vx = (l.getX() - h.lastX) * 0.91;
                vz = (l.getZ() - h.lastZ) * 0.91;
            } else {
                Vector v = h.entity.getVelocity();
                vx = v.getX();
                vz = v.getZ();
            }
            h.lastX = l.getX();
            h.lastZ = l.getZ();
            if (PopSequence.airborne(h)) {
                return new double[]{0.0, 0.0};
            }
            double length = Math.sqrt(vx * vx + vz * vz);
            if (length > 1.0) {
                vx /= length;
                vz /= length;
            }
            return new double[]{vx, vz};
        }

        private boolean landed(Entity e) {
            if (e.isOnGround()) {
                return true;
            }
            Block below = e.getLocation().subtract(0.0, 0.2, 0.0).getBlock();
            return !below.isPassable();
        }

        private void release(Held h, boolean slowFall) {
            this.held.remove(h.entity.getUniqueId());
            PopSequence.clearWeakness(h);
            Entity e = h.entity;
            if (!e.isValid()) {
                return;
            }
            if (!(e instanceof Player)) {
                e.setGravity(true);
            }
            if (h.pearl) {
                e.setVelocity(new Vector(0.0, -0.1, 0.0));
            }
            if (slowFall && e instanceof LivingEntity) {
                LivingEntity le = (LivingEntity)e;
                this.slowFall(le, 100);
            }
        }

        void finish() {
            if (this.finished) {
                return;
            }
            this.finished = true;
            this.frozen = false;
            if (this.task != null) {
                this.task.cancel();
            }
            for (Totem t : this.totems) {
                t.remove();
            }
            for (Held h : new ArrayList<Held>(this.held.values())) {
                this.release(h, true);
            }
            PopSequence.this.active.remove(this);
        }
    }

    private final class Held {
        final Entity entity;
        final boolean living;
        final boolean pearl;
        HeldPhase phase = HeldPhase.RISE;
        double apexY;
        double peakY;
        boolean weak;
        double lastX;
        double lastZ;
        int slamTicks;

        Held(PopSequence popSequence, Entity entity) {
            this.entity = entity;
            this.living = entity instanceof LivingEntity;
            this.pearl = entity instanceof EnderPearl;
            this.lastX = entity.getLocation().getX();
            this.lastZ = entity.getLocation().getZ();
        }
    }

    private static enum HeldPhase {
        RISE,
        HOVER,
        SLAM,
        PEARL;

    }

    private final class Totem {
        final Color color;
        final ItemDisplay display;
        final Location pos;
        double angle;
        double scale = 1.0;
        int returnTicks;
        double fallen;
        boolean done;

        Totem(PopSequence popSequence, Color color, ItemDisplay display, Location pos) {
            this.color = color;
            this.display = display;
            this.pos = pos;
        }

        void sync() {
            if (this.display.isValid()) {
                this.display.teleport(this.pos);
            }
        }

        void remove() {
            this.done = true;
            if (this.display.isValid()) {
                this.display.remove();
            }
        }
    }

    private static enum Stage {
        ORBIT,
        FLY,
        FINAL,
        SLAM,
        RETURN,
        PEARLS;

    }
}

