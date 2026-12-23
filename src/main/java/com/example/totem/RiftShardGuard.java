package com.example.totem;

import java.util.ArrayList;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.event.EventException;

/**
 * Stops players that are trapped in the totem pop's gravity wave (airborne while held) from using the
 * Unstable Rift Shard. Only the shard is affected: other warped_fungus_on_a_stick items are untouched.
 *
 * The rift plugin's own interact handler does not honour cancelled events, so cancelling the event is
 * not enough. Instead its registered PlayerInteractEvent listener is wrapped: while the player is
 * trapped the original handler is skipped and the click is cancelled, otherwise it runs untouched.
 */
public final class RiftShardGuard
implements Listener {
    public static final String RIFT_PLUGIN = "UnstableRiftShard";
    public static final String SHARD_KEY = "unstable_rift_shard";
    private final JavaPlugin plugin;
    private final PopSequence sequence;

    public RiftShardGuard(JavaPlugin plugin, PopSequence sequence) {
        this.plugin = plugin;
        this.sequence = sequence;
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals(RIFT_PLUGIN)) {
            this.install();
        }
    }

    public void install() {
        Plugin rift = this.plugin.getServer().getPluginManager().getPlugin(RIFT_PLUGIN);
        if (rift == null || !rift.isEnabled()) {
            return;
        }
        try {
            NamespacedKey key = new NamespacedKey(rift, SHARD_KEY);
            for (RegisteredListener rl : new ArrayList<RegisteredListener>(java.util.Arrays.asList(PlayerInteractEvent.getHandlerList().getRegisteredListeners()))) {
                if (rl.getPlugin() != rift || rl instanceof Guarded) continue;
                PlayerInteractEvent.getHandlerList().unregister(rl);
                PlayerInteractEvent.getHandlerList().register((RegisteredListener)new Guarded(rl, key));
            }
        }
        catch (Exception ex) {
            this.plugin.getLogger().warning("Could not hook the Unstable Rift Shard: " + ex.getMessage());
        }
    }

    /** Puts the rift plugin's original listeners back (called on disable). */
    public void uninstall() {
        try {
            for (RegisteredListener rl : new ArrayList<RegisteredListener>(java.util.Arrays.asList(PlayerInteractEvent.getHandlerList().getRegisteredListeners()))) {
                if (!(rl instanceof Guarded)) continue;
                PlayerInteractEvent.getHandlerList().unregister(rl);
                PlayerInteractEvent.getHandlerList().register(((Guarded)rl).inner);
            }
        }
        catch (Exception ex) {
            this.plugin.getLogger().warning("Could not unhook the Unstable Rift Shard: " + ex.getMessage());
        }
    }

    private boolean blocked(PlayerInteractEvent event, NamespacedKey key) {
        Player player = event.getPlayer();
        if (!this.sequence.isTrapped(player.getUniqueId())) {
            return false;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.WARPED_FUNGUS_ON_A_STICK || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
            return false;
        }
        event.setCancelled(true);
        player.sendActionBar((Component)Component.text((String)"The gravity wave smothers the rift shard.", (TextColor)NamedTextColor.RED));
        return true;
    }

    private final class Guarded
    extends RegisteredListener {
        final RegisteredListener inner;
        private final NamespacedKey key;

        Guarded(RegisteredListener inner, NamespacedKey key) {
            super(inner.getListener(), (EventExecutor)(l, e) -> {}, inner.getPriority(), inner.getPlugin(), inner.isIgnoringCancelled());
            this.inner = inner;
            this.key = key;
        }

        @Override
        public void callEvent(Event event) throws EventException {
            if (event instanceof PlayerInteractEvent && RiftShardGuard.this.blocked((PlayerInteractEvent)event, this.key)) {
                return;
            }
            this.inner.callEvent(event);
        }
    }
}
