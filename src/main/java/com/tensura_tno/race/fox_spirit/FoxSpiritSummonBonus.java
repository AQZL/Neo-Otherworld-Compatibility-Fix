package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.registry.TensuraTNORaces;
import com.tensura_tno.ability.skill.SpiritSummonBalance;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

public final class FoxSpiritSummonBonus {
    private static final int BASE_SUMMON_DURATION = 300;

    private FoxSpiritSummonBonus() {
    }

    public static float getBonusPercentage(Player player) {
        Optional<ManasRaceInstance> raceOpt = RaceAPI.getRaceFrom(player).getRace();
        if (raceOpt.isEmpty()) return 0.0F;

        ManasRace race = raceOpt.get().getRace();
        if (race == null) return 0.0F;

        ResourceLocation raceId = race.getRegistryName();

        if (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "heavenly_fox_sovereign")))  return 0.50F;
        if (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "mystic_fox_master")))        return 0.40F;
        if (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "spirit_fox_contract_master"))) return 0.25F;
        if (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "fox_spirit_envoy")))         return 0.10F;
        if (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "baby_spirit_fox")))          return 0.00F;

        return 0.0F;
    }

    public static boolean isFoxSpiritRace(Player player) {
        Optional<ManasRaceInstance> raceOpt = RaceAPI.getRaceFrom(player).getRace();
        if (raceOpt.isEmpty()) return false;

        ManasRace race = raceOpt.get().getRace();
        if (race == null) return false;

        ResourceLocation raceId = race.getRegistryName();
        ResourceLocation prefix = ResourceLocation.fromNamespaceAndPath("tensura_tno", "");
        return raceId.getNamespace().equals("tensura_tno")
                && (raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "baby_spirit_fox"))
                || raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "fox_spirit_envoy"))
                || raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "spirit_fox_contract_master"))
                || raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "mystic_fox_master"))
                || raceId.equals(ResourceLocation.fromNamespaceAndPath("tensura_tno", "heavenly_fox_sovereign")));
    }

    public static double applyBonus(double baseValue, float bonus) {
        return baseValue * (1.0 + bonus);
    }

    public static int getMaxSummons(Player player) {
        return SpiritSummonBalance.countLimit(getEvolutionLevel(player));
    }

    public static int getSummonDurationSeconds(Player player) {
        ResourceLocation raceId = getRaceId(player);
        if (raceId == null) return BASE_SUMMON_DURATION;

        if (raceId.equals(RL("heavenly_fox_sovereign")))  return BASE_SUMMON_DURATION + 1440;
        if (raceId.equals(RL("mystic_fox_master")))        return BASE_SUMMON_DURATION + 720;
        if (raceId.equals(RL("spirit_fox_contract_master"))) return BASE_SUMMON_DURATION + 360;
        if (raceId.equals(RL("fox_spirit_envoy")))         return BASE_SUMMON_DURATION + 180;
        if (raceId.equals(RL("baby_spirit_fox")))          return BASE_SUMMON_DURATION;

        return BASE_SUMMON_DURATION;
    }

    public static int getEvolutionLevel(Player player) {
        ResourceLocation raceId = getRaceId(player);
        if (raceId == null) return -1;
        if (raceId.equals(RL("heavenly_fox_sovereign")))  return 4;
        if (raceId.equals(RL("mystic_fox_master")))        return 3;
        if (raceId.equals(RL("spirit_fox_contract_master"))) return 2;
        if (raceId.equals(RL("fox_spirit_envoy")))         return 1;
        if (raceId.equals(RL("baby_spirit_fox")))          return 0;
        return -1;
    }

    public static int getCommandCapacity(Player player) {
        return SpiritSummonBalance.capacity(getEvolutionLevel(player));
    }

    private static @org.jetbrains.annotations.Nullable ResourceLocation getRaceId(Player player) {
        Optional<ManasRaceInstance> raceOpt = RaceAPI.getRaceFrom(player).getRace();
        if (raceOpt.isEmpty()) return null;
        ManasRace race = raceOpt.get().getRace();
        return race != null ? race.getRegistryName() : null;
    }

    private static ResourceLocation RL(String path) {
        return ResourceLocation.fromNamespaceAndPath("tensura_tno", path);
    }
}
