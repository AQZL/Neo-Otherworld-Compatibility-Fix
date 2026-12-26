package com.tensura_tno.client.race;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class PlayerFoxSpiritGeoModel extends GeoModel<PlayerFoxSpiritAnimatable> {
    private static final ResourceLocation GEO = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "geo/entity/player_fox_spirit.geo.json");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "animations/entity/player_fox_spirit.animation.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/entity/player_fox_spirit.png");

    static boolean isLoaded() {
        return GeckoLibCache.getBakedModels().containsKey(GEO)
                && GeckoLibCache.getBakedAnimations().containsKey(ANIMATION);
    }

    @Override
    public ResourceLocation getModelResource(PlayerFoxSpiritAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(PlayerFoxSpiritAnimatable animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(PlayerFoxSpiritAnimatable animatable) {
        return ANIMATION;
    }

    @Override
    public RenderType getRenderType(PlayerFoxSpiritAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void setCustomAnimations(PlayerFoxSpiritAnimatable animatable, long instanceId,
                                    AnimationState<PlayerFoxSpiritAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        var p = animatable.getPlayer();
        GeoBone mount = getAnimationProcessor().getBone("white_fox_mount");

        if (mount != null) mount.setHidden(FoxCompanionView.isDeployed(p));

        GeoBone grip = getAnimationProcessor().getBone("mouth_item");
        if (grip != null && !p.swinging && !p.isUsingItem()
                && animatable.heldItem().getItem() instanceof net.minecraft.world.item.TieredItem) {
            grip.setRotZ(-grip.getRotZ() * 1.35F);
            grip.resetStateChanges();
        }
        GeoBone look = getAnimationProcessor().getBone("look");
        if (look == null || p.isSleeping() || p.isDeadOrDying()) return;
        float partial = animationState.getPartialTick();
        float yaw = Mth.clamp(RacePlayerAnimatable.headYaw(p, partial) * 0.65f, -36, 36);
        float pitch = p.isSwimming() || p.isFallFlying() || p.isAutoSpinAttack() ? 0
                : Mth.clamp(p.getViewXRot(partial) * 0.45f, -22, 18);
        look.updateRotation(look.getRotX() - pitch * Mth.DEG_TO_RAD,
                look.getRotY() - yaw * Mth.DEG_TO_RAD, look.getRotZ());
        look.resetStateChanges();
    }
}
