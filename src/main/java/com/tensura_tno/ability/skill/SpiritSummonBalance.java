package com.tensura_tno.ability.skill;

public final class SpiritSummonBalance {
    public static final double MAX_DEPLOYMENT_HEALTH = 1000.0;
    private static final int[] COUNT_LIMITS = {3, 4, 5, 6, 8};
    private static final int[] CAPACITIES = {6, 9, 12, 15, 18};

    private SpiritSummonBalance() {}

    public static int countLimit(int stage) {
        return stage >= 0 && stage < COUNT_LIMITS.length ? COUNT_LIMITS[stage] : 0;
    }

    public static int capacity(int stage) {
        return stage >= 0 && stage < CAPACITIES.length ? CAPACITIES[stage] : 0;
    }

    public static double captureEpRatio(int stage) {
        return stage >= 0 && stage <= 4 ? 0.5 + stage * 0.125 : 0.0;
    }

    public static boolean canCapture(float health, float maxHealth, double targetEp, double ownerEp, int stage) {
        return Float.isFinite(health) && Float.isFinite(maxHealth) && health > 0 && maxHealth > 0
                && health <= maxHealth * 0.2F && canCaptureEp(targetEp, ownerEp, stage);
    }

    public static boolean canCaptureEp(double targetEp, double ownerEp, int stage) {
        return captureEpRatio(stage) > 0 && Double.isFinite(targetEp) && Double.isFinite(ownerEp)
                && targetEp >= 0 && ownerEp > 0 && targetEp <= ownerEp * captureEpRatio(stage);
    }

    public static int slots(double normalMaxHealth) {
        if (!Double.isFinite(normalMaxHealth) || normalMaxHealth <= 0 || normalMaxHealth > MAX_DEPLOYMENT_HEALTH) return 0;
        if (normalMaxHealth <= 50) return 1;
        return normalMaxHealth <= 200 ? 3 : 6;
    }

    public static boolean isStrong(int slots) {
        return slots >= 6;
    }

    public static double summonCost(double baseMagicule, double cultivatedEp) {
        if (!Double.isFinite(baseMagicule) || !Double.isFinite(cultivatedEp)) return Double.MAX_VALUE;
        return Math.max(0, baseMagicule) * 0.5 + Math.max(0, cultivatedEp) * 0.25;
    }
}
