package com.example.totem;

import com.example.totem.CombatLink;
import com.example.totem.TotemItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class CooldownDisplay
implements Runnable,
Listener {
    private final TotemItem totem;
    private final CombatLink combat;

    public CooldownDisplay(TotemItem totem, CombatLink combat) {
        this.totem = totem;
        this.combat = combat;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            long remaining;
            ItemStack held;
            PlayerInventory inv = player.getInventory();
            if (this.totem.isTotemOfLife(inv.getItemInMainHand())) {
                held = inv.getItemInMainHand();
            } else {
                if (!this.totem.isTotemOfLife(inv.getItemInOffHand())) continue;
                held = inv.getItemInOffHand();
            }
            if ((remaining = this.totem.remainingMs(held)) <= 0L || this.combat.isInCombat(player)) continue;
            long seconds = (remaining + 999L) / 1000L;
            String text = String.format("Totem Of Life recharging: %d:%02d", seconds / 60L, seconds % 60L);
            player.sendActionBar((Component)Component.text((String)text, (TextColor)NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        long remaining = 0L;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack == null || !this.totem.isTotemOfLife(stack)) continue;
            remaining = Math.max(remaining, this.totem.remainingMs(stack));
        }
        if (remaining > 0L) {
            player.setCooldown(Material.TOTEM_OF_UNDYING, (int)(remaining / 50L));
        }
    }
}

