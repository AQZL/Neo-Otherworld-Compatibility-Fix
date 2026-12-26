package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.ability.skill.HumanFormSkill;
import com.tensura_tno.race.SlimeRaceHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class PlayerSlimeRenderManager {
    public static final java.util.Set<ResourceLocation> SLIME_RACE_IDS = SlimeRaceHelper.SLIME_RACE_IDS;

    private static final class Holder {
        private static final PlayerSlimeRenderer RENDERER = new PlayerSlimeRenderer();
    }

    private static final ConcurrentMap<UUID, PlayerSlimeAnimatable> ANIMATABLES = new ConcurrentHashMap<>();

    private PlayerSlimeRenderManager() {}

    public static boolean shouldRenderAsSlime(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled()) return false;
        if (player == null) return false;
        if (player.isSpectator()) return false;
        if (isHumanFormActive(player)) return false;
        return isSlimeRace(player);
    }

    public static boolean isSlimeRace(LivingEntity entity) {
        return SlimeRaceHelper.isSlimeRace(entity);
    }

    private static boolean isHumanFormActive(Player player) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale == null) return false;
        return scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null;
    }

    public static PlayerSlimeAnimatable getOrCreate(Player player) {
        return ANIMATABLES.compute(player.getUUID(), (uuid, existing) ->
                existing != null && existing.getPlayer() == player ? existing : new PlayerSlimeAnimatable(player));
    }

    public static void forget(UUID uuid) {
        ANIMATABLES.remove(uuid);
    }

    public static void render(Player player, PoseStack poseStack, MultiBufferSource bufferSource,
                              int packedLight, float partialTick) {
        Holder.RENDERER.renderPlayer(poseStack, getOrCreate(player), bufferSource, packedLight, partialTick);
    }
}
