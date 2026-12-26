package com.tensura_tno.race.fox_spirit;

final class SpiritSummonCombatBalance {
    private static final double TRAINING_EP_SCALE = 100_000.0;

    private SpiritSummonCombatBalance() {
    }

    static double trainingEPGain(double rawGain, double accumulatedEP) {
        if (!Double.isFinite(rawGain) || rawGain <= 0.0 || !Double.isFinite(accumulatedEP)) return 0.0;
        double weight = 1.0 + Math.max(0.0, accumulatedEP) / TRAINING_EP_SCALE;
        double nextWeight = Math.hypot(weight, Math.sqrt(2.0 * (rawGain / TRAINING_EP_SCALE)));

        return rawGain / (0.5 * weight + 0.5 * nextWeight);
    }

    static float healthAfterGrowth(float healthBefore, float maxHealthBefore, float maxHealthAfter) {
        if (healthBefore <= 0.0F) return 0.0F;
        float gainedMaxHealth = Math.max(0.0F, maxHealthAfter - maxHealthBefore);
        return Math.min(maxHealthAfter, healthBefore + gainedMaxHealth);
    }

    static float redirectFraction(int evolutionLevel) {
        return switch (evolutionLevel) {
            case 2 -> 0.30F;
            case 3 -> 0.40F;
            case 4 -> 0.50F;
            default -> 0.0F;
        };
    }

    static float absorbedDamage(float requested, float healthBefore, float absorptionBefore,
                                float healthAfter, float absorptionAfter) {
        float healthLost = Math.max(0.0F, healthBefore - Math.max(0.0F, healthAfter));
        float absorptionLost = Math.max(0.0F, absorptionBefore - Math.max(0.0F, absorptionAfter));
        float absorbed = Math.min(requested, healthLost + absorptionLost);
        return Float.isFinite(absorbed) ? Math.max(0.0F, absorbed) : 0.0F;
    }
}
