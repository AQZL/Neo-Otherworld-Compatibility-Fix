package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.HumanFormSkill;
import com.tensura_tno.race.RaceModelFamily;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;

abstract class PlayerAccessoryLayer<T extends RacePlayerAnimatable>
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final int GHOST = Color.ofRGBA(255, 255, 255, 38).argbInt();
    private final ResourceLocation geometry, animations, texture;
    private final Features features;

    PlayerAccessoryLayer(PlayerRenderer parent, String name) {
        super(parent);
        geometry = asset("geo/entity/" + name + ".geo.json");
        animations = asset("animations/entity/" + name + ".animation.json");
        texture = asset("textures/entity/" + name + ".png");
        features = new Features();
    }

    abstract T forPlayer(AbstractClientPlayer player);

    void fitLeg(PoseStack pose, T accessory) { }

    void fitArm(PoseStack pose, T accessory, boolean left) { }

    boolean shouldRenderBone(T accessory, String name) { return true; }

    static boolean matches(AbstractClientPlayer player, RaceModelFamily family) {
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null || RaceModelFamily.of(race.getRaceId()) != family) return false;
        var scale = player.getAttribute(Attributes.SCALE);
        return scale == null || scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) == null;
    }

    RenderType renderType(ResourceLocation texture, boolean ghost) {
        return ghost ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || player.isSpectator()) return;
        T accessory = forPlayer(player);
        if (accessory == null || !GeckoLibCache.getBakedModels().containsKey(geometry)
                || !GeckoLibCache.getBakedAnimations().containsKey(animations)) return;
        Minecraft client = Minecraft.getInstance();
        boolean ghost = player.isInvisible() && !player.isInvisibleTo(client.player);
        RenderType type = !player.isInvisible() || ghost ? renderType(texture, ghost)
                : client.shouldEntityAppearGlowing(player) ? RenderType.outline(texture) : null;
        if (type == null) return;
        features.draw(accessory, pose, buffers, type, partial, light, ghost);
    }

    private final class Features extends GeoObjectRenderer<T> {
        Features() {
            super(new GeoModel<>() {
                @Override public ResourceLocation getModelResource(T d) { return geometry; }
                @Override public ResourceLocation getTextureResource(T d) { return texture; }
                @Override public ResourceLocation getAnimationResource(T d) { return animations; }
            });
        }

        @Override
        public void preRender(PoseStack pose, T d, BakedGeoModel baked, MultiBufferSource buffers,
                              VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
            objectRenderTranslations.set(pose.last().pose());
        }

        void draw(T d, PoseStack pose, MultiBufferSource buffers, RenderType type, float partial,
                  int light, boolean ghost) {
            var baked = model.getBakedModel(geometry);
            model.handleAnimations(d, d.getInstanceId(), new AnimationState<>(d, 0, 0, partial, false), partial);
            reRender(baked, pose, buffers, d, type, buffers.getBuffer(type), partial, light,
                    LivingEntityRenderer.getOverlayCoords(d.getPlayer(), 0), ghost ? GHOST : -1);
        }

        @Override
        public void renderRecursively(PoseStack pose, T d, GeoBone bone, RenderType type,
                                      MultiBufferSource buffers, VertexConsumer buffer, boolean reRender,
                                      float partial, int light, int overlay, int color) {
            if (!shouldRenderBone(d, bone.getName())) return;
            boolean root = bone.getParent() == null;
            if (root) {
                boolean head = bone.getName().equalsIgnoreCase("head");
                var skin = getParentModel();
                var part = switch (bone.getName()) {
                    case "left_leg" -> skin.leftLeg;
                    case "right_leg" -> skin.rightLeg;
                    case "left_arm" -> skin.leftArm;
                    case "right_arm" -> skin.rightArm;
                    default -> head ? skin.head : skin.body;
                };
                if (!part.visible || (part == skin.body && d.getPlayer().isSleeping())) return;
                pose.pushPose();
                part.translateAndRotate(pose);
                pose.scale(-1, -1, 1);
                boolean arm = part == skin.leftArm || part == skin.rightArm;
                if (arm || part == skin.leftLeg || part == skin.rightLeg) {
                    if (arm) fitArm(pose, d, part == skin.leftArm);
                    else fitLeg(pose, d);
                    pose.translate(-bone.getPivotX() / 16, -bone.getPivotY() / 16, -bone.getPivotZ() / 16);
                } else {
                    pose.translate(0, -24 / 16f, 0);
                }
            }
            try {
                super.renderRecursively(pose, d, bone, type, buffers, buffer, reRender, partial, light, overlay, color);
            } finally {
                if (root) pose.popPose();
            }
        }
    }
}
