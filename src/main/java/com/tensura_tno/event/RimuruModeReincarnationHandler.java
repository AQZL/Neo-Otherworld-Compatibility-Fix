package com.tensura_tno.event;

import java.util.Optional;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.race.SlimeRaceHelper;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.Races;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RimuruModeReincarnationHandler {
    private RimuruModeReincarnationHandler() {}

    public static void completeReincarnation(ServerPlayer player, ManasRace selectedRace,
                                             ManasRaceInstance previousRace) {
        MinecraftServer server = player.getServer();
        if (server == null || (server.isDedicatedServer()
                && !TensuraTNOCompatConfig.isRimuruModeCheckboxEnabled())) {
            return;
        }
        if (selectedRace.getRegistryName() == null
                || !SlimeRaceHelper.SLIME_RACE_IDS.contains(selectedRace.getRegistryName())) {
            return;
        }

        ManasRaceInstance currentRace = RaceAPI.getRaceFrom(player).getRace().orElse(null);

        if (currentRace == null || currentRace == previousRace || currentRace.getRace() != selectedRace) {
            return;
        }

        player.serverLevel().getGameRules().getRule(TensuraGameRules.RIMURU_MODE).set(true, server);

        grantRimuruSkills(player);
    }

    private static void grantRimuruSkills(ServerPlayer player) {
        try {
            for (ManasSkill skill : ReincarnationMenu.RIMURU_SKILLS) {
                TensuraSkillInstance instance = new TensuraSkillInstance(skill);
                instance.getOrCreateTag().putBoolean("NoMagiculeCost", true);
                if (SkillHelper.learnSkill(player, instance)
                        && !ReincarnationMenu.RIMURU_UNIQUE_SKILLS.contains(skill)) {
                    Races races = RaceAPI.getRaceFrom(player);
                    Optional<ManasRaceInstance> optional = races.getRace();
                    if (optional.isPresent()) {
                        optional.get().addIntrinsicSkill(skill);
                        optional.get().markDirty();
                        races.markDirty();
                    }
                }
            }
            TensuraTNOMod.LOGGER.info(
                    "[TensuraTNO] Granted Rimuru-mode skills to {}",
                    player.getGameProfile().getName());
        } catch (Throwable t) {
            TensuraTNOMod.LOGGER.error(
                    "[TensuraTNO] Failed to grant Rimuru-mode skills to {}: {}",
                    player.getGameProfile().getName(), t.toString());
        }
    }
}
