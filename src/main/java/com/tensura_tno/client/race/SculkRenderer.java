package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.SculkForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.RenderUtil;

import java.util.EnumMap;

public final class SculkRenderer extends RacePlayerRenderer<SculkPlayer> {
    private static final EnumMap<SculkForm, SculkRenderer> RENDERERS = new EnumMap<>(SculkForm.class);
    private final Model rig;

    private SculkRenderer(Model rig) {
        super(rig);
        this.rig = rig;
        addRenderLayer(new SculkItemLayer(this, rig.form));
    }

    private static SculkRenderer renderer(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled()) return null;

        var preview = RaceModelPreview.current(player);
        var form = preview == null ? SculkForm.physical(player)
                : preview.getRace().map(race -> SculkForm.forRace(race.getRaceId())).orElse(null);
        if (form == null) return null;
        var renderer = RENDERERS.computeIfAbsent(form, f -> new SculkRenderer(new Model(f)));
        return GeckoLibCache.getBakedModels().containsKey(renderer.rig.geometry)
                && GeckoLibCache.getBakedAnimations().containsKey(renderer.rig.animations) ? renderer : null;
    }

    public static boolean appliesTo(Player player) { return renderer(player) != null; }

    public static int inventoryScale(Player player, int width, int scale) {
        var renderer = renderer(player);
        if (renderer == null) return scale;

        int radius = switch (renderer.rig.form) {
            case SCULK_WORM, SOUL_SHRIEKER -> 12;
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR -> 16;
            case WARDEN, SOUL_ABERRATION, ENFLAMED_ABERRATION -> 18;
            case MAGMA_WORM, OVERLOADING_WORM, VIOLENCE_DEITY -> 22;
            case LIGHTNING_ABERRATION -> 24;
            case REAPER_ABERRATION, DISSONANCE_DEITY -> 26;
        };
        return Math.clamp((width - 2) * 8 / radius, 1, scale);
    }

    public static void cast(Player player, ResourceLocation skill) {
        var renderer = renderer(player);
        if (renderer != null && RaceModelPreview.current(player) == null) renderer.proxy(player).cast(skill);
    }

    private SculkPlayer proxy(Player player) {
        return SculkPlayer.get(player, rig.form, GeckoLibCache.getBakedAnimations().get(rig.animations));
    }

    static void renderSculk(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        var renderer = renderer(player);
        if (renderer == null) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            renderer.renderPlayer(pose, renderer.proxy(player), event.getMultiBufferSource(),
                    event.getPackedLight(), event.getPartialTick());
            event.setCanceled(true);
        } finally {
            pose.popPose();
        }
    }

    @Override boolean rotateOnDeath() { return false; }

    @Override float preparePose(PoseStack pose, Player player, float partial) {
        if (RaceModelPreview.current(player) != null) return RaceModelPreview.modelScale(player);
        float scale = player.getScale();
        if (player.isSleeping()) {
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else {
            if (player.isCrouching()) pose.translate(0, .125f * scale, 0);
            float height = rig.form.posture(player.getPose());
            if (player.isSwimming() || player.isFallFlying() || player.isAutoSpinAttack()) {
                float center = rig.form.height * height * scale * .5f;
                pose.translate(0, center, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-player.getViewXRot(partial)));
                pose.translate(0, -center, 0);
            }
            pose.scale(1, height, 1);
        }
        return scale;
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        var renderer = renderer(player);
        if (renderer == null) return false;
        var model = renderer.rig;
        var form = model.form;
        var baked = GeckoLibCache.getBakedModels().get(model.geometry);
        String part = form.floating() ? "claw" : form.quadruped() ? "front_lower" : "mandible";
        var root = baked.getBone((left ? "left_" : "right_") + part).orElse(null);
        if (root == null) return false;
        float pitch = form.floating() ? 50 : form.quadruped() ? 27 : 85;

        float reach = switch (form) {
            case SCULK_WORM, SOUL_SHRIEKER, MAGMA_WORM, OVERLOADING_WORM -> 3.5f;
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR, SOUL_ABERRATION, DISSONANCE_DEITY -> 2.5f;
            case REAPER_ABERRATION -> 1.5f;
            default -> 0;
        };
        float factor = switch (form) {
            case SCULK_WORM -> 2.6f;
            case SOUL_SHRIEKER -> 1.95f;
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR -> 1.4f;
            case REAPER_ABERRATION -> .55f;
            case VIOLENCE_DEITY -> .82f;
            default -> 1;
        };
        pose.pushPose();
        try {
            arm.translateAndRotate(pose);
            pose.translate((left ? 1 : -1) * (1 + .60f * reach) / 16, (reach - 1) / 16, (1 - .55f * reach) / 16);

            if (form == SculkForm.SCULK_WORM || form == SculkForm.SOUL_SHRIEKER || form == SculkForm.MAGMA_WORM) {
                pose.mulPose(Axis.YP.rotationDegrees(left ? -75 : 75));
            }
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.scale(-factor, -factor, factor);
            RenderUtil.translateAwayFromPivotPoint(pose, root);
            InsectArm.draw(renderer, pose, root, buffers.getBuffer(RenderType.entityCutoutNoCull(model.texture)), light);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static final class Model extends GeoModel<SculkPlayer> {
        final SculkForm form;
        final ResourceLocation geometry, animations, texture;

        Model(SculkForm form) {
            this.form = form;
            geometry = asset("geo/entity/" + form.path + ".geo.json");
            animations = asset("animations/entity/" + form.path + ".animation.json");
            texture = asset("textures/entity/" + form.path + ".png");
        }

        private static ResourceLocation asset(String path) {
            return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
        }

        @Override public ResourceLocation getModelResource(SculkPlayer proxy) { return geometry; }
        @Override public ResourceLocation getTextureResource(SculkPlayer proxy) { return texture; }
        @Override public ResourceLocation getAnimationResource(SculkPlayer proxy) { return animations; }
        @Override public RenderType getRenderType(SculkPlayer proxy, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }

        @Override public void handleAnimations(SculkPlayer proxy, long id, AnimationState<SculkPlayer> state, float partial) {
            RacePlayerAnimatable.syncClock(state);
            proxy.beginFrame(state.getPartialTick());
            super.handleAnimations(proxy, id, state, partial);
        }

        private void mirrorPair(String rightName, String leftName) {
            var right = getAnimationProcessor().getBone(rightName);
            var left = getAnimationProcessor().getBone(leftName);
            if (right == null || left == null) return;
            float x = right.getRotX(), y = right.getRotY(), z = right.getRotZ();
            right.updateRotation(left.getRotX(), -left.getRotY(), -left.getRotZ());
            left.updateRotation(x, -y, -z);
            right.resetStateChanges();
            left.resetStateChanges();
        }

        private void recoverStrike(float weight) {
            for (var bone : getAnimationProcessor().getRegisteredBones()) {
                float roll = bone.getRotZ();
                if (bone.getName().equals("borer")) roll = Mth.wrapDegrees(roll * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                bone.updateRotation(bone.getRotX() * weight, bone.getRotY() * weight, roll * weight);
                bone.updatePosition(bone.getPosX() * weight, bone.getPosY() * weight, bone.getPosZ() * weight);
                bone.updateScale(Mth.lerp(weight, 1, bone.getScaleX()), Mth.lerp(weight, 1, bone.getScaleY()),
                        Mth.lerp(weight, 1, bone.getScaleZ()));
                bone.resetStateChanges();
            }
        }

        @Override public void setCustomAnimations(SculkPlayer proxy, long id, AnimationState<SculkPlayer> state) {
            var player = proxy.getPlayer();
            if (proxy.strikeWeight() < 1) recoverStrike(proxy.strikeWeight());

            if (form.floating() && proxy.leftStrike()) {
                mirrorPair("right_mantle", "left_mantle");
                mirrorPair("right_arm", "left_arm");
                mirrorPair("right_claw", "left_claw");
                for (var bone : getAnimationProcessor().getRegisteredBones()) {
                    String name = bone.getName();
                    if (name.equals("body") || name.equals("head") || name.startsWith("segment_") || name.equals("tail_tip")) {
                        bone.updateRotation(bone.getRotX(), -bone.getRotY(), -bone.getRotZ());
                        bone.setPosX(-bone.getPosX());
                        bone.resetStateChanges();
                    }
                }
            }

            if (proxy.striking() && !form.floating() && !proxy.heldItem().isEmpty()) {
                var jaw = getAnimationProcessor().getBone("jaw");
                if (jaw != null) {
                    jaw.setRotX(Mth.clamp(jaw.getRotX(), -.12f, .12f));
                    jaw.resetStateChanges();
                }
            }
            var root = getAnimationProcessor().getBone("root");
            if (root != null) {
                float y = root.getPosY();
                if (proxy.digging()) {
                    root.setRotX(root.getRotX() * .24f);
                    root.setPosZ(root.getPosZ() * .25f);
                    root.setPosY(Math.max(-form.height * 4, y * .16f));
                } else if (y > 0) root.setPosY(y * .12f);
                root.resetStateChanges();
            }
            var head = getAnimationProcessor().getBone("head");
            if (head == null || player.isDeadOrDying() || player.isSleeping() || proxy.digging()) return;
            float partial = state.getPartialTick();
            float yaw = Mth.clamp(RacePlayerAnimatable.headYaw(player, partial), -30, 30);
            float pitch = player.isSwimming() || player.isFallFlying() || player.isAutoSpinAttack() ? 0
                    : Mth.clamp(player.getViewXRot(partial) * .42f, -22, form.quadruped() ? 20 : 12);
            head.updateRotation(head.getRotX() - pitch * Mth.DEG_TO_RAD,
                    head.getRotY() - yaw * Mth.DEG_TO_RAD, head.getRotZ());
            head.resetStateChanges();
        }
    }
}
