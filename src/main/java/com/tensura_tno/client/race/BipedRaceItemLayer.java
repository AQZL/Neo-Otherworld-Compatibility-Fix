package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

class BipedRaceItemLayer<T extends RacePlayerAnimatable> extends BlockAndItemGeoLayer<T> {
    private final String leftHand;
    private final String rightHand;

    BipedRaceItemLayer(GeoRenderer<T> renderer, String leftHand, String rightHand) {
        super(renderer);
        this.leftHand = leftHand;
        this.rightHand = rightHand;
    }

    @Override
    protected @Nullable ItemStack getStackForBone(GeoBone bone, T proxy) {
        String name = bone.getName();
        if (!name.equals(leftHand) && !name.equals(rightHand)) return null;
        var p = proxy.getPlayer();
        boolean main = (p.getMainArm() == HumanoidArm.LEFT) == name.equals(leftHand);
        ItemStack stack = main ? p.getMainHandItem() : p.getOffhandItem();
        return stack.isEmpty() ? null : stack;
    }

    @Override
    protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, T proxy) {
        return leftHand.equals(bone.getName()) ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    @Override
    protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, T proxy,
                                      MultiBufferSource buffers, float partial, int light, int overlay) {
        var player = proxy.getPlayer();
        boolean left = leftHand.equals(bone.getName());
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        if (stack.getUseAnimation() == UseAnim.BLOCK) pose.translate(0, 0.125f, -0.25f);
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack,
                getTransformTypeForStack(bone, stack, proxy), left, pose, buffers, player.level(),
                light, overlay, player.getId());
    }
}
