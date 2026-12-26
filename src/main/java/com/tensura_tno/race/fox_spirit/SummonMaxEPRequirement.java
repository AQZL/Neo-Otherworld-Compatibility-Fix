package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.ability.skill.SpiritSummonSkill.SpiritSummonPockets;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.tensura.race.template.EvolutionRequirement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class SummonMaxEPRequirement extends EvolutionRequirement {
    private static final String TAG_MAX_SUMMON_BONUS_EP = "maxSummonBonusEP";

    private final double requiredEP;

    public SummonMaxEPRequirement(double requiredEP) {
        this.requiredEP = requiredEP;
    }

    @Override
    public float getProgress(ManasRaceInstance instance, LivingEntity entity) {
        if (!(entity instanceof Player)) return 0.0F;
        if (entity instanceof ServerPlayer player) restoreFromPockets(instance, player);
        return Progress.fraction(getRecordedMaxSummonBonusEP(instance), requiredEP);
    }

    @Override
    public Component getRequirementComponent(ManasRaceInstance instance, LivingEntity entity) {
        return Component.translatable("tensura_tno.evolution_menu.summon_max_ep_requirement", formatEP(requiredEP));
    }

    private static String formatEP(double value) {
        if (value >= 1_000_000_000.0) return stripTrailing(value / 1_000_000_000.0) + "G";
        if (value >= 1_000_000.0)     return stripTrailing(value / 1_000_000.0) + "M";
        if (value >= 1_000.0)         return stripTrailing(value / 1_000.0) + "k";
        return String.valueOf((long) value);
    }

    private static String stripTrailing(double v) {
        long lv = (long) v;
        return lv == v ? String.valueOf(lv) : String.format("%.1f", v);
    }

    public static void updateMaxSummonBonusEP(ManasRaceInstance instance, double currentMax) {
        CompoundTag tag = instance.getOrCreateTag();
        double recorded = tag.getDouble(TAG_MAX_SUMMON_BONUS_EP);
        double updated = Progress.maximum(recorded, currentMax);
        if (Double.compare(updated, recorded) != 0) {
            tag.putDouble(TAG_MAX_SUMMON_BONUS_EP, updated);
            instance.markDirty();
        }
    }

    static void restoreFromPockets(ManasRaceInstance instance, ServerPlayer player) {
        double maxEP = getRecordedMaxSummonBonusEP(instance);
        for (CompoundTag entry : SpiritSummonPockets.getAbsorbedEntries(player)) {
            maxEP = Progress.maximum(maxEP, entry.getDouble("bonus_ep"));
        }
        updateMaxSummonBonusEP(instance, maxEP);
    }

    static double getRecordedMaxSummonBonusEP(ManasRaceInstance instance) {
        return Progress.maximum(0.0, instance.getOrCreateTag().getDouble(TAG_MAX_SUMMON_BONUS_EP));
    }

    static final class Progress {
        private Progress() {}

        static double maximum(double recorded, double candidate) {
            double validRecorded = Double.isFinite(recorded) && recorded > 0.0 ? recorded : 0.0;
            double validCandidate = Double.isFinite(candidate) && candidate > 0.0 ? candidate : 0.0;
            return Math.max(validRecorded, validCandidate);
        }

        static float fraction(double maxEP, double requiredEP) {
            if (!Double.isFinite(requiredEP) || requiredEP <= 0.0) return 0.0F;
            return (float) Math.min(1.0, maximum(0.0, maxEP) / requiredEP);
        }
    }

    public double getRequiredEP() {
        return requiredEP;
    }
}
