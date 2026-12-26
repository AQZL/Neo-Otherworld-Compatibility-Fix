package com.tensura_tno.compat.greatsage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class GreatSageAnalysisCycle {
    private static final String VERSION = "tno_cycle_version";
    private static final String FRACTION = "tno_cycle_fraction";

    private GreatSageAnalysisCycle() { }

    public static int period(String tier) {
        return switch (tier) {
            case "common", "intrinsic" -> 60 * 20;
            case "extra" -> 3 * 60 * 20;
            case "unique" -> 6 * 60 * 20;
            case "ultimate" -> 10 * 60 * 20;
            default -> 0;
        };
    }

    public static void initialize(CompoundTag slot, int period) {
        slot.putInt(VERSION, 1);
        slot.putInt("total", period);
        slot.putInt("left", period);
        slot.putDouble(FRACTION, 0);
        slot.remove("residue");
    }

    public static boolean advance(CompoundTag slot, int period, int budget) {
        if (period <= 0) return false;
        if (slot.getInt(VERSION) != 1 || slot.getInt("total") != period
                || slot.getInt("left") <= 0 || slot.getInt("left") > period) {
            initialize(slot, period);
        }
        double fraction = slot.getDouble(FRACTION);
        if (!Double.isFinite(fraction) || fraction < 0 || fraction >= 1) fraction = 0;
        fraction += rate(slot.getInt("share"), budget);
        int elapsed = (int) Math.floor(fraction + 1.0e-9);
        slot.putDouble(FRACTION, Math.max(0, fraction - elapsed));
        int left = slot.getInt("left") - elapsed;
        boolean complete = left <= 0;
        slot.putInt("left", complete ? period : left);
        return complete;
    }

    public static double rate(int share, int budget) {
        return budget <= 0 ? 0 : Math.clamp((double) share / budget, 0, 1);
    }

    public static void rebalance(ListTag slots, int budget) {
        budget = Math.max(0, budget);
        if (slots.isEmpty()) return;
        for (int i = 0; i < slots.size(); i++) {
            slots.getCompound(i).putInt("share", budget / slots.size() + (i < budget % slots.size() ? 1 : 0));
        }
    }

    public static void normalize(ListTag slots, int budget) {
        long total = 0;
        for (int i = 0; i < slots.size(); i++) {
            int share = Math.clamp(slots.getCompound(i).getInt("share"), 0, Math.max(0, budget));
            slots.getCompound(i).putInt("share", share);
            total += share;
        }
        if (total > Math.max(0, budget)) rebalance(slots, budget);
    }

    public static void allocate(ListTag slots, String id, int wanted, int budget) {
        budget = Math.max(0, budget);
        normalize(slots, budget);
        int selected = -1;
        for (int i = 0; i < slots.size(); i++) {
            if (slots.getCompound(i).getString("skill").equals(id)) { selected = i; break; }
        }
        if (selected < 0) return;
        int share = Math.clamp(wanted, 0, budget);
        slots.getCompound(selected).putInt("share", share);
        int remaining = budget - share;
        for (int i = 0; i < slots.size(); i++) {
            if (i == selected) continue;
            CompoundTag other = slots.getCompound(i);
            int keep = Math.min(other.getInt("share"), remaining);
            other.putInt("share", keep);
            remaining -= keep;
        }
    }

    public static double awardedMastery(double before, double maximum, int roll, Double proposed) {
        if (!Double.isFinite(before) || before < 0 || !Double.isFinite(maximum)
                || maximum <= before || proposed == null || !Double.isFinite(proposed)) return before;
        double target = Math.min(maximum, before + Math.clamp(roll, 1, 2));

        return Math.clamp(proposed, before, target);
    }
}
