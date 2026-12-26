package com.tensura_tno.client.race;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class PlayerLizardmanGeoModel extends GeoModel<PlayerLizardmanAnimatable> {
    private static final ResourceLocation GEO = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "geo/entity/player_lizardman.geo.json");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "animations/entity/player_lizardman.animation.json");

    private static final ResourceLocation[] BODY_TEXTURES = {
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_green.png"),
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_blue.png"),
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_purple.png"),
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_yellow.png"),
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_red.png"),
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/lizardman/lizardman_dark_green.png")
    };

    private static final String[] HIDDEN_BONES = {
            "wings", "leftWing", "rightWing", "hair",
            "headArmor", "bodyArmor", "rightArmArmor", "leftArmArmor",
            "leftLegArmor", "rightLegArmor", "leftBootArmor", "rightBootArmor"
    };

    @Override
    public ResourceLocation getModelResource(PlayerLizardmanAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(PlayerLizardmanAnimatable animatable) {
        Player player = animatable.getPlayer();
        if (player == null) return BODY_TEXTURES[0];
        int index = Math.floorMod(player.getUUID().hashCode(), BODY_TEXTURES.length);
        return BODY_TEXTURES[index];
    }

    @Override
    public ResourceLocation getAnimationResource(PlayerLizardmanAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(PlayerLizardmanAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void setCustomAnimations(PlayerLizardmanAnimatable animatable, long instanceId,
                                    AnimationState<PlayerLizardmanAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        hideEntityOnlyBones();
        animatable.applyPose(getAnimationProcessor(), animationState.getPartialTick());
    }

    private void hideEntityOnlyBones() {
        for (String name : HIDDEN_BONES) {
            GeoBone bone = this.getAnimationProcessor().getBone(name);
            if (bone != null && !bone.isHidden()) {
                bone.setHidden(true);
            }
        }
    }
}
