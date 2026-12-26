package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.SpiritSummonSkill;
import com.tensura_tno.network.ContractLittleFoxPackets;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.race.api.RaceEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public final class SpiritSummonRaceSyncHandler {
    private static final Set<ResourceLocation> FOX_SPIRIT_RACE_IDS = Set.of(
            id("baby_spirit_fox"),
            id("fox_spirit_envoy"),
            id("spirit_fox_contract_master"),
            id("mystic_fox_master"),
            id("heavenly_fox_sovereign")
    );

    private static volatile boolean registered = false;

    private SpiritSummonRaceSyncHandler() {}

    public static void register() {
        if (registered) return;
        synchronized (SpiritSummonRaceSyncHandler.class) {
            if (registered) return;
            RaceEvents.SET_RACE.register((oldInstance, owner, newInstance, evolution, teleport, message) -> {
                if (!(owner instanceof ServerPlayer player)) return EventResult.pass();
                if (newInstance == null) return EventResult.pass();
                ResourceLocation newRaceId = newInstance.getRace().getRegistryName();
                if (newRaceId == null) return EventResult.pass();
                if (!FOX_SPIRIT_RACE_IDS.contains(newRaceId)) return EventResult.pass();

                newInstance.getOrCreateTag().putBoolean(ContractLittleFoxPackets.DEPLOYED,
                        ContractLittleFoxPackets.hasDeployedFox(player));
                int count = SpiritSummonSkill.SpiritSummonPockets.getAbsorbedEntities(player).size();
                newInstance.getOrCreateTag().putInt("absorbedTypesCount", count);
                SummonMaxEPRequirement.restoreFromPockets(newInstance, player);
                if (oldInstance != null) {
                    SummonMaxEPRequirement.updateMaxSummonBonusEP(newInstance,
                            SummonMaxEPRequirement.getRecordedMaxSummonBonusEP(oldInstance));
                    if (evolution) {
                        SummonMaxEPRequirement.updateMaxSummonBonusEP(oldInstance,
                                SummonMaxEPRequirement.getRecordedMaxSummonBonusEP(newInstance));
                    }
                }
                return EventResult.pass();
            });
            registered = true;
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }
}
