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
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Map;
import java.util.WeakHashMap;

public final class RaceHeadLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation MODEL = asset("geo/entity/player_elf_ears.geo.json");
    private static final ResourceLocation TEXTURE = asset("textures/entity/player_elf_ears.png");
    private static final ResourceLocation ANIMATIONS = asset("animations/entity/player_elf_ears.animation.json");
    private static final Color GHOST = Color.ofRGBA(255, 255, 255, 38);
    private final AccessoryRenderer renderer = new AccessoryRenderer();
    private final Map<AbstractClientPlayer, Ears> ears = new WeakHashMap<>();

    public RaceHeadLayer(PlayerRenderer parent) {
        super(parent);
    }

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        var head = getParentModel().head;
        if (!head.visible || player.isSpectator() || !TensuraTNOCompatConfig.isRacePlayerModelsEnabled()) return;
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null) return;
        var family = RaceModelFamily.of(race.getRaceId());
        boolean hasHorns = family == RaceModelFamily.GOBLIN;
        if (!hasHorns && family != RaceModelFamily.ELF) return;
        var scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null) return;
        OgreHorns horns = hasHorns ? OgreHorns.forPlayer(player.getUUID()) : null;
        var texture = hasHorns ? horns.texture : TEXTURE;
        var baked = GeckoLibCache.getBakedModels().get(hasHorns ? horns.model : MODEL);
        if (baked == null || (!hasHorns && !GeckoLibCache.getBakedAnimations().containsKey(ANIMATIONS))) return;

        Minecraft client = Minecraft.getInstance();
        boolean ghost = player.isInvisible() && !player.isInvisibleTo(client.player);
        RenderType type;
        if (!player.isInvisible()) type = RenderType.entityCutoutNoCull(texture);
        else if (ghost) type = RenderType.entityTranslucent(texture);
        else if (client.shouldEntityAppearGlowing(player)) type = RenderType.outline(texture);
        else return;

        pose.pushPose();
        try {
            head.translateAndRotate(pose);

            pose.scale(-1, -1, 1);
            pose.translate(0, -24 / 16f, 0);
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
            if (hasHorns) {
                var buffer = buffers.getBuffer(type);
                int color = ghost ? GHOST.argbInt() : -1;
                for (var root : baked.topLevelBones()) {
                    for (var bone : root.getChildBones()) {
                        renderer.renderCubesOfBone(pose, bone, buffer, light, overlay, color);
                    }
                }
                return;
            }
            Ears pair = ears.computeIfAbsent(player, ignored -> new Ears());
            pair.walking = amount > 0.04f && player.onGround() && !player.isPassenger()
                    && !player.isSleeping() && !player.isVisuallySwimming() && !player.isFallFlying();
            pair.tick = player.tickCount;
            pair.overlay = overlay;
            pair.ghost = ghost;
            renderer.render(pose, pair, buffers, type, buffers.getBuffer(type), light, partial);
        } finally {
            pose.popPose();
        }
    }

    static final class Ears implements GeoAnimatable {
        static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.elf_ears.walk");
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private boolean walking, ghost;
        private int tick, overlay;

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "earrings", 2, state -> {
                if (walking) return state.setAndContinue(WALK);
                state.resetCurrentAnimation();
                return PlayState.STOP;
            }));
        }

        @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
        @Override public double getTick(Object ignored) { return tick; }
        @Override public double getBoneResetTime() { return 3; }
    }

    private static final class AccessoryRenderer extends GeoObjectRenderer<Ears> {
        AccessoryRenderer() {
            super(new GeoModel<>() {
                @Override public ResourceLocation getModelResource(Ears ears) { return MODEL; }
                @Override public ResourceLocation getTextureResource(Ears ears) { return TEXTURE; }
                @Override public ResourceLocation getAnimationResource(Ears ears) { return ANIMATIONS; }
            });
        }

        @Override public int getPackedOverlay(Ears ears, float u, float partial) { return ears.overlay; }
        @Override public Color getRenderColor(Ears ears, float partial, int light) { return ears.ghost ? GHOST : Color.WHITE; }

        @Override
        public void preRender(PoseStack pose, Ears ears, BakedGeoModel model, MultiBufferSource buffers,
                              VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
            objectRenderTranslations.set(pose.last().pose());
        }
    }
}
