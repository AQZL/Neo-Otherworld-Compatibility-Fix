package com.tensura_tno.compat.greatsage;

import dev.dedek.greatsage.GreatSageCommonConfig;
import dev.dedek.greatsage.GreatSageGameRules;
import dev.dedek.greatsage.network.VoiceReplyPayload;
import dev.dedek.greatsage.server.AnalysisManager;
import dev.dedek.greatsage.server.SageProgress;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class GreatSageAnalysisTraining {
    private GreatSageAnalysisTraining() { }

    public static boolean allowed(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && GreatSageGameRules.tools(player) && GreatSageGameRules.access(player);
    }

    public static void start(ServerPlayer player, String rawId, ListTag slots) {
        if (!allowed(player)) { refuse(player, "greatsage.analysis.unavailable"); return; }
        ResourceLocation id = rawId == null ? null : ResourceLocation.tryParse(rawId.trim());
        if (id == null) { refuse(player, "greatsage.analysis.unknown"); return; }
        for (int i = 0; i < slots.size(); i++) {
            if (id.toString().equals(slots.getCompound(i).getString("skill"))) {
                refuse(player, "greatsage.analysis.busy"); return;
            }
        }
        int capacity = SageProgress.slots(player);
        if (slots.size() >= capacity) { refuse(player, "greatsage.analysis.noSlot", capacity); return; }
        ManasSkillInstance instance = SkillAPI.getSkillsFrom(player).getSkill(id).orElse(null);
        if (instance == null) { refuse(player, "greatsage.analysis.notOwned"); return; }
        if (!(instance.getSkill() instanceof Skill skill) || skill.getType() == null) {
            refuse(player, "greatsage.analysis.unknown"); return;
        }
        if (!Double.isFinite(instance.getMastery()) || instance.getMastery() < 0) {
            refuse(player, "greatsage.analysis.notLearned"); return;
        }
        if (instance.isTemporarySkill() || instance.shouldRemove()) {
            refuse(player, "greatsage.analysis.temporary"); return;
        }
        if (instance.isMastered(player) || instance.getMastery() >= instance.getMaxMastery()) {
            refuse(player, "greatsage.analysis.alreadyMastered"); return;
        }
        String tier = tier(skill);
        int period = GreatSageAnalysisCycle.period(tier);
        if (period == 0 || forbidden(id, tier)) { refuse(player, "greatsage.analysis.forbidden"); return; }
        if (!SageProgress.rankAllowed(player, tier)) {
            refuse(player, "greatsage.analysis.rankLocked", Component.translatable("greatsage.tier." + tier)); return;
        }
        double cost = skill.getAcquiringMagiculeCost(instance);
        if (!Double.isFinite(cost) || cost < 0) { refuse(player, "greatsage.analysis.invalidCost"); return; }
        if (cost > 0) {
            var existence = TensuraStorages.getExistenceFrom(player);
            if (existence == null || !Double.isFinite(existence.getMagicule()) || existence.getMagicule() < cost) {
                refuse(player, "greatsage.analysis.noMagicule", Math.round(cost)); return;
            }
            existence.setMagicule(existence.getMagicule() - cost);
        }
        CompoundTag slot = new CompoundTag();
        slot.putString("skill", id.toString());
        slot.putDouble("cost", cost);
        GreatSageAnalysisCycle.initialize(slot, period);
        slots.add(slot);
        GreatSageAnalysisCycle.rebalance(slots, SageProgress.budget(player));
        AnalysisManager.sync(player, "voice.kaiseki_kaishi", "");
    }

    public static boolean tick(ServerPlayer player, ListTag slots) {
        if (slots.isEmpty()) return false;
        if (!allowed(player)) {
            slots.clear();
            AnalysisManager.sync(player, "", "");
            return false;
        }
        boolean changed = false;
        boolean removed = false;
        String completed = "";
        int budget = SageProgress.budget(player);
        GreatSageAnalysisCycle.normalize(slots, budget);
        for (int i = slots.size() - 1; i >= 0; i--) {
            CompoundTag slot = slots.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(slot.getString("skill"));
            ManasSkillInstance instance = id == null ? null : SkillAPI.getSkillsFrom(player).getSkill(id).orElse(null);
            if (i >= SageProgress.slots(player) || !trainable(player, instance, id)) {
                slots.remove(i);
                removed = true;
                continue;
            }
            Skill skill = (Skill) instance.getSkill();
            int period = GreatSageAnalysisCycle.period(tier(skill));
            if (!GreatSageAnalysisCycle.advance(slot, period, budget)) continue;
            int roll = 1 + player.getRandom().nextInt(2);
            double before = instance.getMastery();
            GreatSageMasteryAward proposed = new GreatSageMasteryAward(before, instance.getMaxMastery(), roll);
            if (!SkillEvents.SKILL_MASTERY.invoker().master(instance, player, proposed).isFalse()) {
                double after = GreatSageAnalysisCycle.awardedMastery(before, instance.getMaxMastery(), roll, proposed.get());
                if (after > before) {
                    instance.setMastery(after);
                    if (instance.isMastered(player)) {
                        instance.onSkillMastered(player);
                        skill.addMasteryStatistic(player);
                        slots.remove(i);
                        removed = true;
                        completed = id.toString();
                        SageProgress.analysisFinished(player);
                    }
                    SkillAPI.getSkillsFrom(player).updateSkill(instance, true);
                }
            }
            changed = true;
        }
        if (removed) GreatSageAnalysisCycle.rebalance(slots, budget);
        if (changed || removed || player.tickCount % 20 == 0) {
            AnalysisManager.sync(player, completed.isEmpty() ? "" : "voice.kaiseki_kanryou", completed);
        }
        return !completed.isEmpty();
    }

    private static boolean trainable(ServerPlayer player, ManasSkillInstance instance, ResourceLocation id) {
        if (instance == null || !(instance.getSkill() instanceof Skill skill) || skill.getType() == null
                || !Double.isFinite(instance.getMastery()) || instance.getMastery() < 0
                || instance.isTemporarySkill() || instance.shouldRemove() || instance.isMastered(player)
                || instance.getMastery() >= instance.getMaxMastery()) return false;
        String tier = tier(skill);
        return GreatSageAnalysisCycle.period(tier) > 0 && SageProgress.rankAllowed(player, tier) && !forbidden(id, tier);
    }

    private static String tier(Skill skill) {
        return skill.getType().getSerializedName().toLowerCase(Locale.ROOT);
    }

    private static boolean forbidden(ResourceLocation id, String tier) {
        Integer exact = paired(GreatSageCommonConfig.ANALYSIS_SKILL_TIMES.get(), id.toString());
        if (exact != null) return exact <= 0;
        Integer factor = paired(GreatSageCommonConfig.ANALYSIS_CLASS_FACTORS.get(), tier);
        return factor != null && factor <= 0;
    }

    private static Integer paired(List<? extends String> entries, String key) {
        for (String entry : entries) {
            int split = entry.indexOf('=');
            if (split > 0 && key.equalsIgnoreCase(entry.substring(0, split).trim())) {
                try { return Integer.parseInt(entry.substring(split + 1).trim()); }
                catch (NumberFormatException ignored) { return null; }
            }
        }
        return null;
    }

    private static void refuse(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
        AnalysisManager.sync(player, "", "");

        List<String> replyArgs = Arrays.stream(args)
                .map(arg -> arg instanceof Component label ? GreatSageVoiceArguments.labelArgument(label) : String.valueOf(arg))
                .toList();
        PacketDistributor.sendToPlayer(player, new VoiceReplyPayload(List.of(), key, replyArgs));
    }
}
