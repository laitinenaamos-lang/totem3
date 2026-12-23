package com.example.totem;

import com.example.totem.TotemItem;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class TotemOwnership
implements Runnable,
Listener {
    private final JavaPlugin plugin;
    private final TotemItem totem;

    public TotemOwnership(JavaPlugin plugin, TotemItem totem) {
        this.plugin = plugin;
        this.totem = totem;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scan(player);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.scan(event.getPlayer());
    }

    @EventHandler(ignoreCancelled=true)
    public void onPickup(EntityPickupItemEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (!(livingEntity instanceof Player)) {
            return;
        }
        Player player = (Player)livingEntity;
        if (!this.totem.isTotemOfLife(event.getItem().getItemStack())) {
            return;
        }
        this.plugin.getServer().getScheduler().runTask((Plugin)this.plugin, () -> {
            if (player.isOnline()) {
                this.scan(player);
            }
        });
    }

    private void scan(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int slot = 0; slot < contents.length; ++slot) {
            ItemStack updated;
            ItemStack stack = contents[slot];
            if (stack == null || !this.totem.isTotemOfLife(stack) || (updated = this.totem.claim(stack, player.getUniqueId())) == null) continue;
            boolean wasCoolingDown = !this.totem.isReady(stack);
            inv.setItem(slot, updated);
            if (!wasCoolingDown || !this.totem.isReady(updated)) continue;
            player.setCooldown(Material.TOTEM_OF_UNDYING, 0);
        }
    }
}

