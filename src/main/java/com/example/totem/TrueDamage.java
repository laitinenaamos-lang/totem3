package com.example.totem;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

public final class TrueDamage {
    private TrueDamage() {
    }

    public static boolean deal(LivingEntity target, double amount, Entity source) {
        if (target.isDead()) {
            return false;
        }
        double before = target.getHealth() + target.getAbsorptionAmount();
        target.setNoDamageTicks(0);
        if (source != null) {
            target.damage(0.01, source);
        } else {
            target.damage(0.01);
        }
        if (target.isDead()) {
            return true;
        }
        double after = target.getHealth() + target.getAbsorptionAmount();
        if (after >= before) {
            return false;
        }
        double health = target.getHealth();
        if (health - amount <= 0.0) {
            target.setNoDamageTicks(0);
            if (source != null) {
                target.damage(10000.0, source);
            } else {
                target.damage(10000.0);
            }
            return true;
        }
        target.setHealth(health - amount);
        return true;
    }
}

