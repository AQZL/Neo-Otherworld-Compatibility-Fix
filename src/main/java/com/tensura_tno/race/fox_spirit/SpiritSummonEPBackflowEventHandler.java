package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.SpiritSummonSkill;
import com.tensura_tno.ability.skill.SpiritSummonHealth;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.registry.TensuraTNOSkills;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.data.TensuraEntityTags;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Optional;

import java.util.UUID;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public class SpiritSummonEPBackflowEventHandler {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        Entity killerEntity = event.getSource().getEntity();
        if (!(killerEntity instanceof Mob killerMob)) return;

        if (killerMob instanceof FoxSpiritEntity) return;

        ServerPlayer owner = findSpiritSummonOwner(killerMob);
        if (owner == null) return;

        tryEPBackflow(killerMob, victim, owner);
    }

    private static ServerPlayer findSpiritSummonOwner(Mob mob) {
        try {
            IExistence ex = TensuraStorages.getExistenceFrom(mob);
            UUID summonerUUID = ex.getSummoner();
            if (summonerUUID == null) return null;

            var summonedAbility = ex.getSummonedAbility();
            if (summonedAbility == null) return null;
            if (summonedAbility.getSkill() != TensuraTNOSkills.SPIRIT_SUMMON.get()) return null;

            if (mob.level() instanceof ServerLevel sl) {
                Entity owner = sl.getEntity(summonerUUID);
                if (owner instanceof ServerPlayer player) return player;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static void tryEPBackflow(Mob summon, LivingEntity victim, ServerPlayer owner) {
        if (victim.getType().is(TensuraEntityTags.EP_DROP_EXCLUDED)) return;
        try {
            if (TensuraStorages.getExistenceFrom(victim).isSkippingEPDrop()) return;
        } catch (Exception ignored) {
            return;
        }

        double epGain = EnergyHelper.getEPGain(victim, summon, true);
        if (!Double.isFinite(epGain) || epGain <= 0) return;

        int multiplier = victim.level().getGameRules().getInt(TensuraGameRules.EP_GAIN_MULTIPLIER);
        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(summon.getType());
        if (entityId == null) return;
        double accumulatedEP = SpiritSummonSkill.SpiritSummonPockets.getBonusEP(owner, entityId.toString());
        double gainedEP = SpiritSummonCombatBalance.trainingEPGain(epGain * multiplier, accumulatedEP);
        if (gainedEP <= 0) return;

        try {
            TensuraStorages.getExistenceFrom(victim).setSkippingEPDrop(true);
        } catch (Exception ignored) {}

        double baseEPBefore = EnergyHelper.getBaseMaxEP(summon);
        float healthBefore = summon.getHealth();
        float maxHealthBefore = summon.getMaxHealth();
        double halfEP = gainedEP / 2.0;
        EnergyHelper.gainAura(summon, halfEP, EnergyHelper.GainType.MAX);
        EnergyHelper.gainMagicule(summon, halfEP, EnergyHelper.GainType.MAX);

        if (Double.isFinite(baseEPBefore) && baseEPBefore > 0.0) {
            AttributeInstance hpAttr = summon.getAttribute(Attributes.MAX_HEALTH);
            if (hpAttr != null) {
                SpiritSummonHealth.applyTraining(hpAttr, gainedEP, baseEPBefore);
                summon.setHealth(SpiritSummonCombatBalance.healthAfterGrowth(
                        healthBefore, maxHealthBefore, summon.getMaxHealth()));
            }
        }

        SpiritSummonSkill.SpiritSummonPockets.addBonusEP(owner, entityId.toString(), gainedEP);

        syncMaxBonusEPToRaceTag(owner, entityId.toString());

        SpiritSummonDeploymentEventHandler.recheckOwner(owner);
    }

    private static void syncMaxBonusEPToRaceTag(ServerPlayer owner, String entityId) {
        double currentEP = SpiritSummonSkill.SpiritSummonPockets.getBonusEP(owner, entityId);
        Optional<ManasRaceInstance> raceOpt = RaceAPI.getRaceFrom(owner).getRace();
        raceOpt.ifPresent(instance -> SummonMaxEPRequirement.updateMaxSummonBonusEP(instance, currentEP));
    }
}
