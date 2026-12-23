package com.example.totem;

import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public final class TotemItem {
    private final NamespacedKey key;
    private final NamespacedKey cooldownKey;
    private final NamespacedKey ownerKey;

    public TotemItem(Plugin plugin) {
        this.key = new NamespacedKey(plugin, "totem_of_life");
        this.cooldownKey = new NamespacedKey(plugin, "cooldown_until");
        this.ownerKey = new NamespacedKey(plugin, "owner");
    }

    public ItemStack create() {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.itemName(Component.text((String)"Totem Of Life", (TextColor)NamedTextColor.GREEN).decoration(TextDecoration.BOLD, true));
        meta.lore(List.of(Component.text((String)"Hold to fool death itself and make anyone who tried to bring you down, perish in to the depts of hell", (TextColor)NamedTextColor.DARK_PURPLE).decoration(TextDecoration.ITALIC, true), Component.text((String)"Grants the ability to control time around you and summon servants at your command", (TextColor)NamedTextColor.DARK_PURPLE).decoration(TextDecoration.ITALIC, true), this.plain("30 minute cooldown. Ability cooldown 5 mins", (TextColor)NamedTextColor.RED)));
        meta.getPersistentDataContainer().set(this.key, PersistentDataType.BYTE, (Object)1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isTotemOfLife(ItemStack item) {
        if (item == null || item.getType() != Material.TOTEM_OF_UNDYING || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(this.key, PersistentDataType.BYTE);
    }

    public boolean isHolding(Player player) {
        PlayerInventory inv = player.getInventory();
        return this.isTotemOfLife(inv.getItemInMainHand()) || this.isTotemOfLife(inv.getItemInOffHand());
    }

    public boolean isReady(ItemStack item) {
        return this.remainingMs(item) <= 0L;
    }

    public long remainingMs(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }
        Long until = (Long)meta.getPersistentDataContainer().get(this.cooldownKey, PersistentDataType.LONG);
        if (until == null) {
            return 0L;
        }
        return until - System.currentTimeMillis();
    }

    public ItemStack withCooldown(ItemStack item, long until) {
        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) {
            return copy;
        }
        meta.getPersistentDataContainer().set(this.cooldownKey, PersistentDataType.LONG, (Object)until);
        copy.setItemMeta(meta);
        return copy;
    }

    public ItemStack withoutCooldown(ItemStack item) {
        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) {
            return copy;
        }
        meta.getPersistentDataContainer().remove(this.cooldownKey);
        copy.setItemMeta(meta);
        return copy;
    }

    public ItemStack claim(ItemStack item, UUID player) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String owner = (String)pdc.get(this.ownerKey, PersistentDataType.STRING);
        if (player.toString().equals(owner)) {
            return null;
        }
        pdc.set(this.ownerKey, PersistentDataType.STRING, (Object)player.toString());
        if (owner != null) {
            pdc.remove(this.cooldownKey);
        }
        ItemStack copy = item.clone();
        copy.setItemMeta(meta);
        return copy;
    }

    private Component plain(String text, TextColor color) {
        return Component.text((String)text, (TextColor)color).decoration(TextDecoration.ITALIC, false);
    }
}

