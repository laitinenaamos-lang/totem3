package com.example.totem;

import com.example.totem.TotemItem;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class SwapAbility
implements Listener {
    private final JavaPlugin plugin;
    private final TotemItem totem;

    public SwapAbility(JavaPlugin javaPlugin) {
        this.plugin = javaPlugin;
        this.totem = new TotemItem((Plugin)javaPlugin);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onSwap(PlayerSwapHandItemsEvent playerSwapHandItemsEvent) {
        Player player = playerSwapHandItemsEvent.getPlayer();
        if (!player.isSneaking()) {
            return;
        }
        PlayerInventory playerInventory = player.getInventory();
        if (!this.totem.isTotemOfLife(playerInventory.getItemInMainHand()) && !this.totem.isTotemOfLife(playerInventory.getItemInOffHand())) {
            return;
        }
        playerSwapHandItemsEvent.setCancelled(true);
        PluginCommand pluginCommand = this.plugin.getCommand("totemability1");
        if (pluginCommand == null) {
            return;
        }
        CommandExecutor commandExecutor = pluginCommand.getExecutor();
        if (commandExecutor != null) {
            commandExecutor.onCommand((CommandSender)player, (Command)pluginCommand, "totemability1", new String[0]);
        }
    }
}

