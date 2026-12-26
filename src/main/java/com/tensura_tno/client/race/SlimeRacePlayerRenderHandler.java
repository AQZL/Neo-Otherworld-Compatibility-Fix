package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class SlimeRacePlayerRenderHandler {
    private SlimeRacePlayerRenderHandler() {}

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled()) return;
        Player player = event.getEntity();
        if (player.isSpectator() && PlayerSlimeRenderManager.isSlimeRace(player)) {
            event.setCanceled(true);
            return;
        }
        if (!PlayerSlimeRenderManager.shouldRenderAsSlime(player)) return;

        event.setCanceled(true);

        PoseStack poseStack = event.getPoseStack();

        poseStack.pushPose();
        try {
            PlayerSlimeRenderManager.render(
                    player,
                    poseStack,
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick());
        } catch (Throwable t) {
            TensuraTNOMod.LOGGER.error(
                    "[TensuraTNO] Failed to render slime for player {}: {}",
                    player.getGameProfile().getName(), t.toString());
        } finally {
            poseStack.popPose();
        }
    }
}
