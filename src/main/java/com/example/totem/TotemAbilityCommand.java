package com.example.totem;

import com.example.totem.TotemEvoker;
import com.example.totem.TotemItem;
import com.example.totem.TotemVindicators;
import java.util.HashMap;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class TotemAbilityCommand
implements CommandExecutor {
    public static final long COOLDOWN_MS = 300000L;
    private final TotemItem totem;
    private final TotemVindicators vindicators;
    private final TotemEvoker evokers;
    private final HashMap<UUID, Long> lastUse = new HashMap();

    public TotemAbilityCommand(TotemItem totem, TotemVindicators vindicators, TotemEvoker evokers) {
        this.totem = totem;
        this.vindicators = vindicators;
        this.evokers = evokers;
    }

    public void resetCooldown(UUID player) {
        this.lastUse.remove(player);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage((Component)Component.text((String)"Only players can use this.", (TextColor)NamedTextColor.RED));
            return true;
        }
        Player player = (Player)sender;
        boolean hasTotem = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (!this.totem.isTotemOfLife(item)) continue;
            hasTotem = true;
            break;
        }
        if (!hasTotem) {
            player.sendMessage((Component)Component.text((String)"You need a Totem Of Life to use this.", (TextColor)NamedTextColor.RED));
            return true;
        }
        long now = System.currentTimeMillis();
        Long last = this.lastUse.get(player.getUniqueId());
        long remaining = (last != null ? last : 0L) + 300000L - now;
        if (remaining > 0L) {
            long seconds = (remaining + 999L) / 1000L;
            player.sendMessage((Component)Component.text((String)("The ability is ready in " + seconds / 60L + "m " + seconds % 60L + "s."), (TextColor)NamedTextColor.RED));
            return true;
        }
        this.lastUse.put(player.getUniqueId(), now);
        this.evokers.summon(player);
        player.sendActionBar((Component)Component.text((String)"An Evoker answers your call.", (TextColor)NamedTextColor.GREEN));
        return true;
    }
}

