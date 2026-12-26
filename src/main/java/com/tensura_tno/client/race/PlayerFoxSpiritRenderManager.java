package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.race.fox_spirit.FoxSpiritPlayerFormHelper;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class PlayerFoxSpiritRenderManager {
    public static final Set<ResourceLocation> FOX_SPIRIT_RACE_IDS = Set.of(
            id("baby_spirit_fox"),
            id("fox_spirit_envoy"),
            id("spirit_fox_contract_master"),
            id("mystic_fox_master"),
            id("heavenly_fox_sovereign")
    );

    private static final class Holder {
        private static final PlayerFoxSpiritRenderer RENDERER = new PlayerFoxSpiritRenderer();
    }

    private static final ConcurrentMap<UUID, PlayerFoxSpiritAnimatable> ANIMATABLES =
            new ConcurrentHashMap<>();

    private PlayerFoxSpiritRenderManager() {
    }

    public static boolean shouldRenderAsFoxSpirit(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled()) return false;
        return FoxSpiritPlayerFormHelper.shouldUseFoxForm(player) && PlayerFoxSpiritGeoModel.isLoaded();
    }

    public static boolean isFoxSpiritRace(LivingEntity entity) {
        if (entity == null) return false;
        try {
            return RaceAPI.getRaceFrom(entity).getRace()
                    .map(instance -> instance.getRace().getRegistryName())
                    .filter(java.util.Objects::nonNull)
                    .map(FOX_SPIRIT_RACE_IDS::contains)
                    .orElse(false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static PlayerFoxSpiritAnimatable getOrCreate(Player player) {
        return ANIMATABLES.compute(player.getUUID(), (uuid, existing) ->
                existing != null && existing.getPlayer() == player ? existing : new PlayerFoxSpiritAnimatable(player));
    }

    public static void forget(UUID uuid) {
        ANIMATABLES.remove(uuid);
    }

    public static void render(Player player, PoseStack poseStack, MultiBufferSource bufferSource,
                              int packedLight, float partialTick) {
        Holder.RENDERER.renderPlayer(poseStack, getOrCreate(player), bufferSource, packedLight, partialTick);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("tensura_tno", path);
    }
}
