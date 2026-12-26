package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.HumanFormSkill;
import com.tensura_tno.race.RaceModelFamily;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.UseAnim;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class HarpyRenderer extends GeoObjectRenderer<HarpyPlayer> {
    private static final ResourceLocation MODEL = asset("geo/entity/player_harpy.geo.json");
    private static final ResourceLocation ANIMATIONS = asset("animations/entity/player_harpy.animation.json");
    private static final ResourceLocation TEXTURE = asset("textures/entity/player_harpy.png");
    private static final Map<UUID, HarpyPlayer> PLAYERS = new HashMap<>();
    private static final String[] REQUIRED_BONES = {"Root", "Waist", "Head", "RightArm", "LeftArm",
            "RightWingRoot", "LeftWingRoot", "Tail", "RightFoot", "LeftFoot"};
    private static final HarpyRenderer RENDERER = new HarpyRenderer();
    private static final int GHOST = Color.ofRGBA(255, 255, 255, 38).argbInt();
    private BakedGeoModel checkedModel;
    private boolean hasRequiredBones;

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    private HarpyRenderer() {
        super(new GeoModel<>() {
            @Override public ResourceLocation getModelResource(HarpyPlayer bird) { return MODEL; }
            @Override public ResourceLocation getTextureResource(HarpyPlayer bird) { return TEXTURE; }
            @Override public ResourceLocation getAnimationResource(HarpyPlayer bird) { return ANIMATIONS; }
        });
    }

    static void forget(UUID id) { PLAYERS.remove(id); }

    public static boolean appliesTo(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || player.isSpectator()) return false;
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null || RaceModelFamily.of(race.getRaceId()) != RaceModelFamily.HARPY) return false;
        var scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null) return false;
        return GeckoLibCache.getBakedAnimations().containsKey(ANIMATIONS)
                && RENDERER.supports(GeckoLibCache.getBakedModels().get(MODEL));
    }

    private boolean supports(BakedGeoModel baked) {
        if (baked == null) return false;
        if (baked != checkedModel) {
            checkedModel = baked;
            hasRequiredBones = true;
            for (String name : REQUIRED_BONES) {
                if (baked.getBone(name).isEmpty()) {
                    hasRequiredBones = false;
                    break;
                }
            }
        }
        return hasRequiredBones;
    }

    public static SkinPose renderPlayer(AbstractClientPlayer player, PlayerModel<?> skin, PoseStack pose,
                                        MultiBufferSource buffers, int light, float partial) {
        if (!skin.body.visible || !appliesTo(player)) return null;
        HarpyPlayer bird = PLAYERS.compute(player.getUUID(), (id, old) ->
                old != null && old.getPlayer() == player ? old : new HarpyPlayer(player));
        return RENDERER.draw(bird, skin, pose, buffers, light, partial);
    }

    private SkinPose draw(HarpyPlayer bird, PlayerModel<?> skin, PoseStack pose, MultiBufferSource buffers,
                          int light, float partial) {
        Player player = bird.getPlayer();
        BakedGeoModel baked = model.getBakedModel(MODEL);
        var bones = model.getAnimationProcessor();
        GeoBone root = bones.getBone("Root"), waist = bones.getBone("Waist"), head = bones.getBone("Head");
        GeoBone right = bones.getBone("RightArm"), left = bones.getBone("LeftArm");

        model.handleAnimations(bird, bird.getInstanceId(), new AnimationState<>(bird, 0, 0, partial, false), partial);
        SkinPose saved = new SkinPose(skin);
        skin.leftLeg.visible = skin.rightLeg.visible = skin.leftPants.visible = skin.rightPants.visible = false;

        if (player.isCrouching()) pose.translate(0, -2 / 15f, 0);
        if (skin.riding && (player.getVehicle() instanceof Boat || player.getVehicle() instanceof AbstractMinecart)) {
            pose.translate(0, root.getPosY() / 16f, 0);
        }
        float viewPitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
        float flightPitch = player.isFallFlying() && !player.isAutoSpinAttack()
                ? Mth.clamp(viewPitch, -55 * Mth.DEG_TO_RAD, 55 * Mth.DEG_TO_RAD) : 0;
        if (flightPitch != 0) {
            pose.translate(0, 0.75f, 0);
            pose.mulPose(Axis.XP.rotation(flightPitch));
            pose.translate(0, -0.75f, 0);
        }
        Minecraft client = Minecraft.getInstance();
        boolean ghost = player.isInvisible() && !player.isInvisibleTo(client.player);
        RenderType type = !player.isInvisible() ? RenderType.entityCutoutNoCull(TEXTURE)
                : ghost ? RenderType.entityTranslucent(TEXTURE)
                : client.shouldEntityAppearGlowing(player) ? RenderType.outline(TEXTURE) : null;
        int side = bird.mirrored() ? -1 : 1;
        if (type != null) {
            bones.getBone("RightWingRoot").setHidden(player.isSleeping());
            bones.getBone("LeftWingRoot").setHidden(player.isSleeping());
            bones.getBone("Tail").setHidden(player.isSleeping());
            pose.pushPose();
            try {
                pose.translate(0, 24 / 16f, 0);
                pose.scale(-side, -1, 1);
                reRender(baked, pose, buffers, bird, type, buffers.getBuffer(type), partial, light,
                        LivingEntityRenderer.getOverlayCoords(player, 0), ghost ? GHOST : -1);
            } finally {
                pose.popPose();
            }
        }

        pose.translate(0, (12 - root.getPosY()) / 16f, 0);
        var waistRotation = new Quaternionf().rotationZYX(side * waist.getRotZ(), -side * waist.getRotY(), -waist.getRotX());
        pose.mulPose(waistRotation);
        pose.translate(0, -12 / 16f, 0);
        skin.body.setPos(0, 0, 0);
        skin.body.setRotation(0, 0, 0);
        if (!player.isVisuallySwimming() && !player.isSleeping() && !player.isAutoSpinAttack()) {
            applyArms(bird, skin, right, left, waistRotation, flightPitch, viewPitch);
            float look = player.isFallFlying() ? viewPitch - flightPitch : skin.head.xRot;
            skin.head.setPos(side * head.getPosX(), -head.getPosY(), head.getPosZ());
            skin.head.setRotation(look - head.getRotX(), skin.head.yRot - side * head.getRotY(), side * head.getRotZ());
        }
        syncOverlays(skin);
        return saved;
    }

    private static void applyArms(HarpyPlayer bird, PlayerModel<?> skin, GeoBone right, GeoBone left,
                                  Quaternionf waistRotation, float flightPitch, float viewPitch) {
        Player player = bird.getPlayer();
        var action = bird.action();

        if (player.isUsingItem() && (action == null || player.getUseItem().getUseAnimation() == UseAnim.SPEAR)
                || player.swinging && action == null || action == HarpyPlayer.Motion.BOW
                || action == HarpyPlayer.Motion.CROSSBOW || HarpyPlayer.charged(player.getMainHandItem())
                || HarpyPlayer.charged(player.getOffhandItem())) {
            float correction = skin.crouching ? -0.4f : 0;
            if (aims(skin.rightArmPose) || aims(skin.leftArmPose)) correction += viewPitch - skin.head.xRot;
            var inverse = new Quaternionf().rotationX(flightPitch).mul(waistRotation).conjugate();
            SkinPose.alignArm(skin.rightArm, -5, inverse, correction);
            SkinPose.alignArm(skin.leftArm, 5, inverse, correction);
            return;
        }
        boolean mirror = bird.mirrored();
        applyArm(skin.rightArm, mirror ? left : right, mirror, -5);
        applyArm(skin.leftArm, mirror ? right : left, mirror, 5);
    }

    private static boolean aims(ArmPose pose) {
        return pose == ArmPose.BOW_AND_ARROW || pose == ArmPose.CROSSBOW_HOLD;
    }

    private static void applyArm(ModelPart arm, GeoBone bone, boolean mirror, int x) {
        arm.setPos(x, 2, 0);
        arm.setRotation(-bone.getRotX(), mirror ? bone.getRotY() : -bone.getRotY(),
                mirror ? -bone.getRotZ() : bone.getRotZ());
    }

    private static void syncOverlays(PlayerModel<?> skin) {
        skin.hat.copyFrom(skin.head);
        skin.jacket.copyFrom(skin.body);
        skin.leftSleeve.copyFrom(skin.leftArm);
        skin.rightSleeve.copyFrom(skin.rightArm);
    }

    @Override
    public void preRender(PoseStack pose, HarpyPlayer bird, BakedGeoModel baked, MultiBufferSource buffers,
                          VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
        objectRenderTranslations.set(pose.last().pose());
    }

    public record SkinPose(PlayerModel<?> skin, PartPose body, PartPose head, PartPose left, PartPose right,
                           boolean leftLeg, boolean rightLeg, boolean leftPants, boolean rightPants) {
        SkinPose(PlayerModel<?> skin) {
            this(skin, skin.body.storePose(), skin.head.storePose(), skin.leftArm.storePose(), skin.rightArm.storePose(),
                    skin.leftLeg.visible, skin.rightLeg.visible, skin.leftPants.visible, skin.rightPants.visible);
        }

        static void alignArm(ModelPart arm, int x, Quaternionf inverse, float correction) {
            arm.setPos(x, 2, 0);

            var local = new Matrix3f().set(inverse).rotateZYX(arm.zRot, arm.yRot, arm.xRot + correction);
            double horizontal = Math.hypot(local.m00, local.m01);
            float yRot = (float) Math.atan2(-local.m02, horizontal);
            if (horizontal < 1e-6) {
                arm.setRotation(0, yRot, (float) Math.atan2(-local.m10, local.m11));
            } else {
                arm.setRotation((float) Math.atan2(local.m12, local.m22), yRot,
                        (float) Math.atan2(local.m01, local.m00));
            }
        }

        public void restore() {
            skin.body.loadPose(body);
            skin.head.loadPose(head);
            skin.leftArm.loadPose(left);
            skin.rightArm.loadPose(right);
            skin.leftLeg.visible = leftLeg;
            skin.rightLeg.visible = rightLeg;
            skin.leftPants.visible = leftPants;
            skin.rightPants.visible = rightPants;
            syncOverlays(skin);
        }
    }
}
