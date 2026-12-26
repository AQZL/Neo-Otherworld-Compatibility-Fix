package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.function.Predicate;

abstract class InsectRenderer<T extends MouthItemPlayer> extends RacePlayerRenderer<T> {
    private final Model<T> insect;

    InsectRenderer(Model<T> insect) {
        super(insect);
        this.insect = insect;
        addRenderLayer(new MouthItemLayer<>(this, 0, 0, 0.8f));
    }

    final boolean matches(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || player.isSpectator()) return false;
        var preview = RaceModelPreview.insect(player);
        return (preview != null ? preview == insect.preview : InsectForm.of(player) == insect.form)
                && GeckoLibCache.getBakedModels().containsKey(insect.geometry)
                && GeckoLibCache.getBakedAnimations().containsKey(insect.animations);
    }

    final void draw(RenderPlayerEvent.Pre event, T animal) {
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            renderPlayer(pose, animal, event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick());
            event.setCanceled(true);
        } finally {
            pose.popPose();
        }
    }

    record Foreleg(String joint, String segment, float pitch, float yaw, float roll, float width) {
        Foreleg(String joint, String segment, float pitch, float yaw) {
            this(joint, segment, pitch, yaw, -4, 1.65f);
        }
    }
    private static final Foreleg WALKING_LEG = new Foreleg("fore_shin", "fore_tarsus", 18, 0);

    String forelegPrefix(boolean left) { return left ? "left_" : "right_"; }

    final boolean drawForeleg(Player player, ModelPart arm, boolean left, PoseStack pose,
                              MultiBufferSource buffers, int light, float length) {
        return drawForeleg(player, arm, left, pose, buffers, light, length, WALKING_LEG);
    }

    final boolean drawForeleg(Player player, ModelPart arm, boolean left, PoseStack pose,
                              MultiBufferSource buffers, int light, float length, Foreleg leg) {
        if (!matches(player)) return false;
        var model = GeckoLibCache.getBakedModels().get(insect.geometry);
        String side = forelegPrefix(left);
        var joint = model.getBone(side + leg.joint()).orElse(null);
        var segment = model.getBone(side + leg.segment()).orElse(null);
        if (joint == null || segment == null) return false;
        var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(insect.texture));
        pose.pushPose();
        try {
            arm.translateAndRotate(pose);
            pose.translate((left ? 1 : -1) / 16f, -1 / 16f, 1 / 16f);
            pose.mulPose(Axis.ZP.rotationDegrees(left ? -leg.roll() : leg.roll()));
            pose.mulPose(Axis.XP.rotationDegrees(leg.pitch()));
            if (leg.yaw() != 0) pose.mulPose(Axis.YP.rotationDegrees(left ? -leg.yaw() : leg.yaw()));
            pose.scale(-leg.width(), -length, leg.width());
            pose.translate(-joint.getPivotX() / 16, -joint.getPivotY() / 16, -joint.getPivotZ() / 16);
            drawHandBone(pose, joint, vertices, light);
            drawHandBone(pose, segment, vertices, light);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private void drawHandBone(PoseStack pose, GeoBone bone, VertexConsumer vertices, int light) {
        for (var cube : bone.getCubes()) {
            pose.pushPose();
            try {
                renderCube(pose, cube, vertices, light, OverlayTexture.NO_OVERLAY, -1);
            } finally {
                pose.popPose();
            }
        }
    }

    @Override boolean rotateOnDeath() { return false; }

    @Override float preparePose(PoseStack pose, Player p, float partial) {
        float scale = p.getScale();

        if (RaceModelPreview.insect(p) == insect.preview) return scale * RaceModelPreview.modelScale(p);
        if (p.isSleeping()) {
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else if (p.isFallFlying() || p.isAutoSpinAttack() || p.isSwimming()) {
            pose.translate(0, 0.3f * scale, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-p.getViewXRot(partial)));
            pose.translate(0, -0.55f * scale, 0);
        } else if (p.isVisuallyCrawling()) {
            pose.scale(1, 0.82f, 1);
        } else if (p.isCrouching()) {
            pose.translate(0, 0.125f * scale, 0);
        }
        return scale;
    }

    static class Model<T extends MouthItemPlayer> extends GeoModel<T> {
        private final ResourceLocation geometry, animations, texture;
        private final InsectPreview preview;
        private final InsectForm form;
        private final String headBone;

        Model(String name, InsectPreview preview, InsectForm form) {
            this(name, preview, form, "head");
        }

        Model(String name, InsectPreview preview, InsectForm form, String headBone) {
            this.headBone = headBone;
            this.preview = preview;
            this.form = form;
            geometry = asset("geo/entity/" + name + ".geo.json");
            animations = asset("animations/entity/" + name + ".animation.json");
            texture = asset("textures/entity/" + name + ".png");
        }

        private static ResourceLocation asset(String path) {
            return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
        }

        @Override public ResourceLocation getModelResource(T animal) { return geometry; }
        @Override public ResourceLocation getTextureResource(T animal) { return texture; }
        @Override public ResourceLocation getAnimationResource(T animal) { return animations; }
        @Override public RenderType getRenderType(T animal, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }

        @Override public void setCustomAnimations(T animal, long id, AnimationState<T> state) {
            Player p = animal.getPlayer();
            var head = getAnimationProcessor().getBone(headBone);
            if (head == null || p.isSleeping() || p.isDeadOrDying()) return;
            float partial = state.getPartialTick();
            float yaw = Mth.clamp(RacePlayerAnimatable.headYaw(p, partial), -32, 32);
            float pitch = p.isSwimming() || p.isFallFlying() || p.isAutoSpinAttack() ? 0
                    : Mth.clamp(p.getViewXRot(partial) * 0.45f, -24, 16);
            head.updateRotation(head.getRotX() - pitch * Mth.DEG_TO_RAD,
                    head.getRotY() - yaw * Mth.DEG_TO_RAD, head.getRotZ());
            head.resetStateChanges();
        }
    }

    static final class WingedModel<T extends MouthItemPlayer> extends Model<T> {
        private final Predicate<T> hasFlightLift;

        WingedModel(String name, InsectPreview preview, InsectForm form, Predicate<T> hasFlightLift) {
            super(name, preview, form);
            this.hasFlightLift = hasFlightLift;
        }

        @Override public RenderType getRenderType(T animal, ResourceLocation texture) {
            return RenderType.entityTranslucentCull(texture);
        }

        @Override public void setCustomAnimations(T animal, long id, AnimationState<T> state) {
            super.setCustomAnimations(animal, id, state);
            var body = getAnimationProcessor().getBone("body");
            if (body == null || !hasFlightLift.test(animal)) return;

            float y = body.getPosY();
            body.setPosY(y - Mth.clamp(y, 0, 6) * (5f / 6));
            body.resetStateChanges();
        }
    }
}
