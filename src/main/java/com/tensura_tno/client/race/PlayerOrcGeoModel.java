package com.tensura_tno.client.race;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class PlayerOrcGeoModel extends GeoModel<PlayerOrcAnimatable> {
    private static final ResourceLocation GEO = ResourceLocation.fromNamespaceAndPath(
            "tensura", "geo/entity/orc.geo.json");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "animations/entity/player_orc.animation.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "tensura", "textures/entity/orc/orc_ham.png");

    private static final String[] HIDDEN_BONES = {
            "HeadArmor", "ChestArmor", "RightArmArmor", "LeftArmArmor",
            "RightLegArmor", "LeftLegArmor", "RightBootArmor", "LeftBootArmor",
            "ArmorBelly"
    };

    @Override
    public ResourceLocation getModelResource(PlayerOrcAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(PlayerOrcAnimatable animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(PlayerOrcAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(PlayerOrcAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void setCustomAnimations(PlayerOrcAnimatable animatable, long instanceId,
                                    AnimationState<PlayerOrcAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        hideEntityOnlyBones(animatable.getPlayer());
        animatable.applyPose(getAnimationProcessor(), animationState.getPartialTick());
    }

    private void hideEntityOnlyBones(Player player) {
        for (String name : HIDDEN_BONES) {
            GeoBone bone = this.getAnimationProcessor().getBone(name);
            if (bone != null && !bone.isHidden()) {
                bone.setHidden(true);
            }
        }

        boolean hasChestplate = PlayerRaceArmorRenderCompatibility.hasRenderableArmor(player, EquipmentSlot.CHEST);
        GeoBone belly = this.getAnimationProcessor().getBone("Belly");
        if (belly != null) {
            belly.setHidden(hasChestplate);
        }
    }
}
