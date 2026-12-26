package com.tensura_tno.ability.skill;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public final class SpiritSummonHealth {
    private SpiritSummonHealth() {}

    public static double normalMaxHealth(AttributeInstance health) {
        if (health == null) return Double.NaN;
        return Math.max(normalMaxHealth(health, health.getBaseValue(), 0.0), health.getValue());
    }

    public static double previewMaxHealth(AttributeInstance health, double gainedEP, double baseEP,
                                          double extraRaceBonus) {
        if (health == null) return Double.NaN;
        double base = trainedBaseValue(health, gainedEP, baseEP, extraRaceBonus);
        return Math.max(normalMaxHealth(health, base, extraRaceBonus), health.getValue());
    }

    public static void applyTraining(AttributeInstance health, double gainedEP, double baseEP) {
        if (health == null) return;
        double base = trainedBaseValue(health, gainedEP, baseEP, 0.0);
        if (base != health.getBaseValue()) health.setBaseValue(base);
    }

    private static double trainedBaseValue(AttributeInstance health, double gainedEP, double baseEP,
                                            double extraRaceBonus) {
        double base = health.getBaseValue();
        if (!Double.isFinite(base) || base <= 0 || !Double.isFinite(gainedEP) || gainedEP <= 0
                || !Double.isFinite(baseEP) || baseEP <= 0) return base;

        double normal = Math.max(normalMaxHealth(health, base, extraRaceBonus), health.getValue());
        if (SpiritSummonBalance.slots(normal) == 0) return base;
        double grownBase = base * (1.0 + gainedEP / baseEP);
        if (normalMaxHealth(health, grownBase, extraRaceBonus) <= SpiritSummonBalance.MAX_DEPLOYMENT_HEALTH) {
            return grownBase;
        }

        double low = base;
        double high = Math.min(grownBase, SpiritSummonBalance.MAX_DEPLOYMENT_HEALTH);
        for (int i = 0; i < 64 && Math.nextUp(low) < high; i++) {
            double mid = low + (high - low) / 2.0;
            if (normalMaxHealth(health, mid, extraRaceBonus) <= SpiritSummonBalance.MAX_DEPLOYMENT_HEALTH) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return low;
    }

    private static double normalMaxHealth(AttributeInstance health, double base, double extraRaceBonus) {
        for (AttributeModifier modifier : health.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_VALUE && modifier.amount() > 0) {
                base += modifier.amount();
            }
        }
        double value = base;
        for (AttributeModifier modifier : health.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE && modifier.amount() > 0) {
                value += base * modifier.amount();
            }
        }
        value += base * extraRaceBonus;
        for (AttributeModifier modifier : health.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL && modifier.amount() > 0) {
                value *= 1.0 + modifier.amount();
            }
        }
        return value;
    }
}
