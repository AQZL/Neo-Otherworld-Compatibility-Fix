package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.DaemonForm;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.model.GeoModel;

public final class LesserDaemonRenderer extends RacePlayerRenderer<DaemonPlayer> {
    private static final ResourceLocation MODEL = asset("geo/entity/player_lesser_daemon.geo.json");
    private static final ResourceLocation ANIMATIONS = asset("animations/entity/player_lesser_daemon.animation.json");
    private static final ResourceLocation TEXTURE = asset("textures/entity/player_lesser_daemon.png");
    private static final String[] BACK_PARTS = {"left_wing", "right_wing", "tail"};
    private static final LesserDaemonRenderer INSTANCE = new LesserDaemonRenderer();

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    private LesserDaemonRenderer() {
        super(new Model());
        addRenderLayer(new BipedRaceItemLayer<>(this, "left_item", "right_item"));
    }

    public static boolean appliesTo(Player player) {
        return TensuraTNOCompatConfig.isRacePlayerModelsEnabled() && DaemonForm.of(player) == DaemonForm.LESSER
                && GeckoLibCache.getBakedModels().containsKey(MODEL)
                && GeckoLibCache.getBakedAnimations().containsKey(ANIMATIONS);
    }

    static void renderLesser(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (!appliesTo(player)) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            INSTANCE.renderPlayer(pose, DaemonPlayer.get(player, DaemonForm.LESSER), event.getMultiBufferSource(),
                    event.getPackedLight(), event.getPartialTick());
            event.setCanceled(true);
        } finally {
            pose.popPose();
        }
    }

    @Override float preparePose(PoseStack pose, Player player, float partial) {
        float scale = player.getScale();
        if (player.isSleeping()) {
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.mulPose(Axis.YP.rotationDegrees(270));
        } else if (player.isFallFlying() || player.isAutoSpinAttack() || player.isVisuallySwimming()) {
            float pitch = player.isInWaterOrBubble() || player.isFallFlying() ? player.getViewXRot(partial) : 0;
            pose.translate(0, 0.32f * scale, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.clamp(pitch, -80, 80)));
            pose.translate(0, -0.32f * scale, 0);
            if (player.isVisuallySwimming() && !player.isInWaterOrBubble()) pose.translate(0, -0.16f * scale, 0);
        } else if (player.isCrouching()) {
            pose.translate(0, 0.125f * scale, 0);
            pose.scale(1, 0.85f, 1);
        }
        return 0.99f * scale;
    }

    private static final class Model extends GeoModel<DaemonPlayer> {
        @Override public ResourceLocation getModelResource(DaemonPlayer d) { return MODEL; }
        @Override public ResourceLocation getTextureResource(DaemonPlayer d) { return TEXTURE; }
        @Override public ResourceLocation getAnimationResource(DaemonPlayer d) { return ANIMATIONS; }
        @Override public RenderType getRenderType(DaemonPlayer d, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }

        @Override public void setCustomAnimations(DaemonPlayer d, long id, AnimationState<DaemonPlayer> state) {
            Player player = d.getPlayer();
            var bones = getAnimationProcessor();
            for (String name : BACK_PARTS) {
                var part = bones.getBone(name);
                if (part != null) part.setHidden(player.isSleeping() || (player.isVisuallySwimming() && !player.isInWaterOrBubble()));
            }
            if (player.isSleeping() || player.isDeadOrDying()) return;
            float partial = state.getPartialTick();
            float yaw = -Mth.clamp(RacePlayerAnimatable.headYaw(player, partial), -75, 75) * Mth.DEG_TO_RAD;
            float pitch = player.isFallFlying() || player.isVisuallySwimming() ? 0 : -player.getViewXRot(partial) * Mth.DEG_TO_RAD;
            var head = bones.getBone("head");
            if (head != null) {
                head.updateRotation(head.getRotX() + pitch, head.getRotY() + yaw, head.getRotZ());
                head.resetStateChanges();
            }
            if (d.left) arm("left_arm", "left_hand", d, pitch, yaw);
            if (d.right) arm("right_arm", "right_hand", d, pitch, yaw);
        }

        private void arm(String shoulder, String elbow, DaemonPlayer d, float pitch, float yaw) {
            var top = getAnimationProcessor().getBone(shoulder);
            var lower = getAnimationProcessor().getBone(elbow);
            if (top == null || lower == null) return;
            var body = getAnimationProcessor().getBone("body");
            var root = getAnimationProcessor().getBone("all");
            if (d.aiming && body != null && root != null) {
                pitch -= body.getRotX() + root.getRotX();
                yaw -= body.getRotY();
                yaw += DaemonPlayer.shoulderYaw(d.aimLeft, shoulder.equals("left_arm"), d.drawingBow);
            }
            top.updateRotation(d.aiming ? pitch : 0, d.aiming ? yaw : 0, 0);
            lower.updateRotation(0, 0, 0);
            top.resetStateChanges();
            lower.resetStateChanges();
        }
    }
}
