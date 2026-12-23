package com.example.totem;

import com.example.totem.TotemItem;
import java.util.HashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class GiveTotemCommand
implements CommandExecutor {
    private final TotemItem totem;

    public GiveTotemCommand(TotemItem totem) {
        this.totem = totem;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Player target;
        if (args.length != 0) {
            target = Bukkit.getPlayerExact((String)args[0]);
        } else {
            Player p;
            Player player = target = sender instanceof Player ? (p = (Player)sender) : null;
        }
        if (target == null) {
            String msg = args.length == 0 ? "Usage: /" + label + " <player>" : "Player not found: " + args[0];
            sender.sendMessage((Component)Component.text((String)msg, (TextColor)NamedTextColor.RED));
            return true;
        }
        java.util.HashMap<Integer, ItemStack> leftover = target.getInventory().addItem(new ItemStack[]{this.totem.create()});
        for (ItemStack stack : leftover.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), stack);
        }
        String name = args.length > 0 ? args[0] : "yourself";
        sender.sendMessage((Component)Component.text((String)("Gave a Totem Of Life to " + name + "."), (TextColor)NamedTextColor.GREEN));
        return true;
    }
}

