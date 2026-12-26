package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.DirewolfForm;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.model.GeoModel;

public final class DirewolfRenderer extends RacePlayerRenderer<DirewolfPlayer> {
    private static final ResourceLocation MODEL = asset("geo/entity/player_direwolf.geo.json");
    private static final ResourceLocation ANIMATIONS = asset("animations/entity/player_direwolf.animation.json");
    private static final ResourceLocation TEXTURE = asset("textures/entity/player_direwolf.png");
    private static final DirewolfRenderer INSTANCE = new DirewolfRenderer();

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    private DirewolfRenderer() {
        super(new Model());
        addRenderLayer(new MouthItemLayer<>(this, 1.1f, -0.2f, 1));
    }

    public static boolean appliesTo(Player player) {
        return TensuraTNOCompatConfig.isRacePlayerModelsEnabled() && DirewolfForm.active(player)
                && GeckoLibCache.getBakedModels().containsKey(MODEL)
                && GeckoLibCache.getBakedAnimations().containsKey(ANIMATIONS);
    }

    static void renderWolf(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (!appliesTo(player)) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            INSTANCE.renderPlayer(pose, DirewolfPlayer.get(player), event.getMultiBufferSource(),
                    event.getPackedLight(), event.getPartialTick());
            event.setCanceled(true);
        } finally {
            pose.popPose();
        }
    }

    @Override float preparePose(PoseStack pose, Player p, float partial) {
        float scale = p.getScale();
        if (p.isSleeping()) {
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else if (p.isFallFlying() || p.isAutoSpinAttack() || p.isSwimming()) {
            float center = 0.84f * scale;
            pose.translate(0, 0.40f * scale, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-p.getViewXRot(partial)));
            pose.translate(0, -center, 0);
        } else if (p.isVisuallyCrawling()) {
            pose.scale(1, 0.56f, 1);
        } else if (p.isCrouching()) {
            pose.translate(0, 0.125f * scale, 0);
        }
        return scale;
    }

    private static final class Model extends GeoModel<DirewolfPlayer> {
        @Override public ResourceLocation getModelResource(DirewolfPlayer wolf) { return MODEL; }
        @Override public ResourceLocation getTextureResource(DirewolfPlayer wolf) { return TEXTURE; }
        @Override public ResourceLocation getAnimationResource(DirewolfPlayer wolf) { return ANIMATIONS; }
        @Override public RenderType getRenderType(DirewolfPlayer wolf, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }

        @Override public void setCustomAnimations(DirewolfPlayer wolf, long id, AnimationState<DirewolfPlayer> state) {
            Player p = wolf.getPlayer();
            var head = getAnimationProcessor().getBone("head");
            if (head == null || p.isSleeping() || p.isDeadOrDying()) return;
            float partial = state.getPartialTick();
            float yaw = Mth.clamp(RacePlayerAnimatable.headYaw(p, partial), -45, 45);
            float pitch = p.isSwimming() || p.isFallFlying() || p.isAutoSpinAttack() ? 0
                    : Mth.clamp(p.getViewXRot(partial) * 0.6f, -32, 26);
            head.updateRotation(head.getRotX() - pitch * Mth.DEG_TO_RAD, head.getRotY() - yaw * Mth.DEG_TO_RAD, head.getRotZ());
            head.resetStateChanges();

            var item = wolf.heldItem();
            if (item.isEmpty() || (p.isUsingItem() && (item.getUseAnimation() == UseAnim.EAT
                    || item.getUseAnimation() == UseAnim.DRINK))) return;
            var jaw = getAnimationProcessor().getBone("MiscMouth");
            if (jaw != null) {
                jaw.setRotX(Mth.clamp(jaw.getRotX(), -10 * Mth.DEG_TO_RAD, 10 * Mth.DEG_TO_RAD));
                jaw.resetStateChanges();
            }
        }
    }
}
