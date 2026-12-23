package com.example.totem;

import com.example.totem.TotemItem;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class TotemEffects
implements Runnable {
    public static final int DURATION_TICKS = 40;
    private final TotemItem totem;

    public TotemEffects(TotemItem totem) {
        this.totem = totem;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerInventory inv = player.getInventory();
            ItemStack main = inv.getItemInMainHand();
            ItemStack off = inv.getItemInOffHand();
            if (!this.totem.isTotemOfLife(main) && !this.totem.isTotemOfLife(off)) continue;
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 40, 0, false, false, true));
        }
    }
}

