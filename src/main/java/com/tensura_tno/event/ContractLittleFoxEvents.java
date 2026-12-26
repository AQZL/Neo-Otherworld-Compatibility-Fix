package com.tensura_tno.event;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.SpiritSummonSkill;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.network.ContractLittleFoxPackets;
import com.tensura_tno.registry.TensuraTNOSkills;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import io.github.manasmods.tensura.data.TensuraEntityTags;
import io.github.manasmods.tensura.handler.DeathHandler;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class ContractLittleFoxEvents {
    private ContractLittleFoxEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ContractLittleFoxPackets.syncAppearance(player);
    }

    public static void registerArchitecturyEvents() {
        SkillEvents.REMOVE_SKILL.register((skillInstance, owner, forgetMessage) -> {
            if (!(owner instanceof ServerPlayer player)) return EventResult.pass();
            if (skillInstance == null || skillInstance.getSkill() == null) return EventResult.pass();

            if (skillInstance.getSkill() == TensuraTNOSkills.CONTRACT_LITTLE_FOX.get()) {
                ContractLittleFoxPackets.onSkillReset(player);
            }

            if (skillInstance.getSkill() == TensuraTNOSkills.SPIRIT_SUMMON.get()) {
                SpiritSummonSkill.SpiritSummonPockets.clearAll(player);
                SpiritSummonSkill.removeAllActiveSummons(player);
            }
            return EventResult.pass();
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        if (victim instanceof ServerPlayer player) {
            ContractLittleFoxPackets.onPlayerDeath(player);
            return;
        }

        if (victim instanceof FoxSpiritEntity fox) {
            ContractLittleFoxPackets.onFoxSpiritDeath(fox);
            return;
        }

        if (event.getSource().getEntity() instanceof FoxSpiritEntity killerFox) {
            tryFiftyFiftyEPSplit(killerFox, victim);
        }
    }

    private static void tryFiftyFiftyEPSplit(FoxSpiritEntity fox, LivingEntity victim) {
        if (victim.getType().is(TensuraEntityTags.EP_DROP_EXCLUDED)) return;
        if (TensuraStorages.getExistenceFrom(victim).isSkippingEPDrop()) return;

        var summonerOpt = fox.getSummonerUUID();
        if (summonerOpt.isEmpty()) return;
        if (!(fox.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(summonerOpt.get());
        if (owner == null) return;

        double base = EnergyHelper.getEPGain(victim, fox, false);
        if (base <= 0) return;

        int multiplier = victim.level().getGameRules().getInt(TensuraGameRules.EP_GAIN_MULTIPLIER);

        double full = EnergyHelper.getEPGain(victim, fox, true) * multiplier;
        double half = full * 0.5;

        TensuraStorages.getExistenceFrom(victim).setSkippingEPDrop(true);

        DeathHandler.gainEPEntity(owner, victim, half);
        DeathHandler.gainEPEntity(fox, victim, half);
    }
}
