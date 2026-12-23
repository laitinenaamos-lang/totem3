package com.example.totem;

import com.example.totem.TotemItem;
import java.util.Iterator;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class ItemGuard
implements Listener {
    public static final String MESSAGE = "The Totem Of Life can't be dropped or put in containers.";
    private final TotemItem totem;

    public ItemGuard(TotemItem totem) {
        this.totem = totem;
    }

    @EventHandler(ignoreCancelled=true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!this.totem.isTotemOfLife(event.getItemDrop().getItemStack())) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendActionBar((Component)Component.text((String)MESSAGE, (TextColor)NamedTextColor.RED));
    }

    @EventHandler(ignoreCancelled=true)
    public void onClick(InventoryClickEvent event) {
        HumanEntity who = event.getWhoClicked();
        if (!(who instanceof Player)) {
            return;
        }
        Player player = (Player)who;
        Inventory clicked = event.getClickedInventory();
        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();
        boolean cursorIsTotem = this.totem.isTotemOfLife(cursor);
        boolean currentIsTotem = this.totem.isTotemOfLife(current);
        boolean clickedOwnInventory = clicked != null && clicked.getType() == InventoryType.PLAYER;
        boolean blocked = false;
        if (cursorIsTotem && clicked != null && !clickedOwnInventory) {
            blocked = true;
        }
        if (currentIsTotem && event.isShiftClick() && clickedOwnInventory && event.getInventory().getType() != InventoryType.CRAFTING) {
            blocked = true;
        }
        if (clicked != null && !clickedOwnInventory) {
            if (event.getClick() == ClickType.NUMBER_KEY && event.getHotbarButton() >= 0 && this.totem.isTotemOfLife(player.getInventory().getItem(event.getHotbarButton()))) {
                blocked = true;
            }
            if (event.getClick() == ClickType.SWAP_OFFHAND && this.totem.isTotemOfLife(player.getInventory().getItemInOffHand())) {
                blocked = true;
            }
        }
        if (cursorIsTotem && this.isBundle(current) || currentIsTotem && this.isBundle(cursor)) {
            blocked = true;
        }
        if (blocked) {
            event.setCancelled(true);
            player.sendActionBar((Component)Component.text((String)MESSAGE, (TextColor)NamedTextColor.RED));
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onDrag(InventoryDragEvent event) {
        if (!this.totem.isTotemOfLife(event.getOldCursor())) {
            return;
        }
        int containerSlots = event.getInventory().getSize();
        Set slots = event.getRawSlots();
        boolean touchesContainer = false;
        Iterator iterator = slots.iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            if (slot >= containerSlots) continue;
            touchesContainer = true;
            break;
        }
        if (!touchesContainer) {
            return;
        }
        event.setCancelled(true);
        HumanEntity humanEntity = event.getWhoClicked();
        if (humanEntity instanceof Player) {
            Player player = (Player)humanEntity;
            player.sendActionBar((Component)Component.text((String)MESSAGE, (TextColor)NamedTextColor.RED));
        }
    }

    private boolean isBundle(ItemStack item) {
        return item != null && item.getType().name().endsWith("BUNDLE");
    }
}

