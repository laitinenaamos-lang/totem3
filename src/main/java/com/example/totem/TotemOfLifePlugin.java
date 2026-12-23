package com.example.totem;

import com.example.totem.CombatLink;
import com.example.totem.CooldownDisplay;
import com.example.totem.GiveTotemCommand;
import com.example.totem.ItemGuard;
import com.example.totem.PopBlast;
import com.example.totem.PopBoost;
import com.example.totem.PopSequence;
import com.example.totem.ProjectileShield;
import com.example.totem.SwapAbility;
import com.example.totem.TotemAbilityCommand;
import com.example.totem.TotemEffects;
import com.example.totem.TotemEvoker;
import com.example.totem.TotemItem;
import com.example.totem.TotemListener;
import com.example.totem.TotemOwnership;
import com.example.totem.TotemVindicators;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class TotemOfLifePlugin
extends JavaPlugin {
    private PopSequence sequence;
    private PearlVault vault;
    private RiftShardGuard riftGuard;
    private PopBoost boost;
    private TotemEvoker evokers;

    public void onEnable() {
        PluginCommand ability;
        this.getServer().getPluginManager().registerEvents((Listener)new SwapAbility(this), (Plugin)this);
        TotemItem totem = new TotemItem((Plugin)this);
        ProjectileShield shield = new ProjectileShield(totem);
        PopBlast blast = new PopBlast((Plugin)this);
        CooldownDisplay cooldown = new CooldownDisplay(totem, new CombatLink());
        TotemVindicators vindicators = new TotemVindicators(this);
        TotemOwnership ownership = new TotemOwnership(this, totem);
        this.vault = new PearlVault(this, totem);
        this.sequence = new PopSequence(this, this.vault);
        this.riftGuard = new RiftShardGuard(this, this.sequence);
        this.boost = new PopBoost(this);
        PluginManager events = this.getServer().getPluginManager();
        events.registerEvents((Listener)shield, (Plugin)this);
        events.registerEvents((Listener)blast, (Plugin)this);
        this.evokers = new TotemEvoker(this);
        TotemAbilityCommand abilityCommand = new TotemAbilityCommand(totem, vindicators, this.evokers);
        events.registerEvents((Listener)new TotemListener(this, totem, blast, this.sequence, this.boost, abilityCommand), (Plugin)this);
        events.registerEvents((Listener)this.evokers, (Plugin)this);
        events.registerEvents((Listener)this.boost, (Plugin)this);
        events.registerEvents((Listener)this.sequence, (Plugin)this);
        events.registerEvents((Listener)this.vault, (Plugin)this);
        events.registerEvents((Listener)this.riftGuard, (Plugin)this);
        events.registerEvents((Listener)ownership, (Plugin)this);
        events.registerEvents((Listener)cooldown, (Plugin)this);
        events.registerEvents((Listener)new ItemGuard(totem), (Plugin)this);
        events.registerEvents((Listener)vindicators, (Plugin)this);
        PluginCommand give = this.getCommand("givetotem");
        if (give != null) {
            give.setExecutor((CommandExecutor)new GiveTotemCommand(totem));
        }
        if ((ability = this.getCommand("totemability1")) != null) {
            ability.setExecutor((CommandExecutor)abilityCommand);
        }
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)shield, 1L, 1L);
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)this.vault, 1L, 1L);
        this.riftGuard.install();
        this.getServer().getScheduler().runTask((Plugin)this, () -> this.riftGuard.install());
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)new TotemEffects(totem), 0L, 5L);
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)ownership, 5L, 5L);
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)cooldown, 20L, 20L);
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)vindicators, 20L, 10L);
        this.getServer().getScheduler().runTaskTimer((Plugin)this, (Runnable)this.evokers, 1L, 1L);
    }

    public void onDisable() {
        if (this.riftGuard != null) {
            this.riftGuard.uninstall();
        }
        if (this.vault != null) {
            this.vault.shutdown();
        }
        if (this.evokers != null) {
            this.evokers.shutdown();
        }
        if (this.sequence != null) {
            this.sequence.shutdown();
        }
        if (this.boost != null) {
            this.boost.shutdown();
        }
    }
}

