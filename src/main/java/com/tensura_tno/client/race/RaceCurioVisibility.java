package com.tensura_tno.client.race;

import com.tensura_tno.race.DaemonForm;
import com.tensura_tno.race.InsectForm;
import com.tensura_tno.race.RaceModelFamily;
import com.tensura_tno.race.SculkForm;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.function.Predicate;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class RaceCurioVisibility {
    private RaceCurioVisibility() {}

    public static boolean shouldHide(LivingEntity entity) {
        if (!(entity instanceof AbstractClientPlayer player) || player.isSpectator()) return false;
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null) return false;
        var replacement = bodyReplacement(race.getRaceId());
        return replacement != null && replacement.test(player);
    }

    static @Nullable Predicate<AbstractClientPlayer> bodyReplacement(@Nullable ResourceLocation id) {
        if (id == null) return null;
        return switch (RaceModelFamily.of(id)) {
            case ELF, GOBLIN, FAIRY, BEASTFOLK -> null;
            case MERFOLK -> MerfolkTailLayer::appliesTo;
            case HARPY -> HarpyRenderer::appliesTo;
            case WIGHT -> WightRenderer::appliesTo;
            case DIREWOLF -> DirewolfRenderer::appliesTo;
            case OTHER -> otherReplacement(id);
        };
    }

    private static @Nullable Predicate<AbstractClientPlayer> otherReplacement(ResourceLocation id) {
        if (PlayerKumodesuRenderManager.SPIDER_RACE_IDS.contains(id)) return PlayerKumodesuRenderManager::shouldRenderAsSpider;
        if (PlayerSlimeRenderManager.SLIME_RACE_IDS.contains(id)) return PlayerSlimeRenderManager::shouldRenderAsSlime;
        if (PlayerLizardmanRenderManager.LIZARDMAN_RACE_IDS.contains(id)) return PlayerLizardmanRenderManager::shouldRenderAsLizardman;
        if (PlayerOrcRenderManager.ORC_RACE_IDS.contains(id)) return PlayerOrcRenderManager::shouldRenderAsOrc;
        if (PlayerFoxSpiritRenderManager.FOX_SPIRIT_RACE_IDS.contains(id)) return PlayerFoxSpiritRenderManager::shouldRenderAsFoxSpirit;
        if (DaemonForm.forRace(id) == DaemonForm.LESSER) return LesserDaemonRenderer::appliesTo;
        if (SculkForm.forRace(id) != null) return SculkRenderer::appliesTo;

        return switch (InsectForm.forRace(id)) {
            case ANT -> AntRenderer::appliesTo;
            case BEE -> BeeRenderer::appliesTo;
            case BEETLE -> BeetleRenderer::appliesTo;
            case MANTIS -> MantisRenderer::appliesTo;
            case CENTIPEDE -> CentipedeRenderer::appliesTo;
            case SCORPION -> ScorpionRenderer::appliesTo;
            case ANT_INSECTAR -> AntAccessoryLayer::appliesTo;
            case BEE_INSECTAR -> BeeAccessoryLayer::appliesTo;
            case CENTIPEDE_INSECTAR -> CentipedeAccessoryLayer::appliesTo;
            case BEETLE_INSECTAR, MANTIS_INSECTAR, SCORPION_INSECTAR -> InsectLimbLayer::appliesTo;
            case NONE -> null;
        };
    }
}
