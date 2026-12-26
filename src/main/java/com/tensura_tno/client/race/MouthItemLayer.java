package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.TorchBlock;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

final class MouthItemLayer<T extends MouthItemPlayer> extends BlockAndItemGeoLayer<T> {
    private final float height, depth, size;

    MouthItemLayer(RacePlayerRenderer<T> renderer, float height, float depth, float size) {
        super(renderer);
        this.height = height;
        this.depth = depth;
        this.size = size;
    }

    @Override protected ItemStack getStackForBone(GeoBone bone, T animal) {
        ItemStack stack = animal.itemForBone(bone.getName());
        return stack.isEmpty() ? null : stack;
    }

    @Override protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, T animal,
                                                MultiBufferSource buffers, float partial, int light, int overlay) {
        var p = animal.getPlayer();
        var renderer = Minecraft.getInstance().getItemRenderer();
        var model = renderer.getModel(stack, p.level(), p, p.getId());
        ItemDisplayContext context = ItemDisplayContext.GROUND;

        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(0, height, depth);
        pose.scale(size, size, size);
        if (stack.is(Items.SHIELD)) {
            context = ItemDisplayContext.NONE;
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(0, 0, 2);
            pose.scale(9, 9, 9);
            pose.translate(0.5f, 0.5f, 0.5f);
        } else if (model.isGui3d() && !stack.is(Items.TRIDENT)) {
            pose.translate(0, -1.3f, -1.6f);
            pose.scale(14, 14, 14);
            pose.translate(0, -0.1875f, 0);
        } else {
            boolean tool = stack.getItem() instanceof TieredItem || stack.is(Items.TRIDENT) || stack.is(Items.MACE);
            boolean torch = stack.getItem() instanceof BlockItem block && block.getBlock() instanceof TorchBlock;
            boolean bow = stack.getItem() instanceof BowItem;
            boolean stick = stack.is(Items.STICK) || stack.is(Items.BLAZE_ROD) || stack.is(Items.BREEZE_ROD);
            pose.mulPose(Axis.XP.rotationDegrees(12.5f));
            if (tool) {
                var hand = animal.heldHand();
                boolean left = BipedRaceAnimatable.armFor(p.getMainArm(), hand) == HumanoidArm.LEFT;
                float progress = p.swinging && p.swingingArm == hand && !p.isUsingItem() ? p.getAttackAnim(partial) : 0;
                pose.mulPose(Axis.YP.rotationDegrees(MouthItemPlayer.sweepAngle(left, progress)));
                pose.mulPose(Axis.ZP.rotationDegrees(-15 * Mth.sin(progress * Mth.PI)));
            }
            pose.mulPose(Axis.ZP.rotationDegrees(tool || stick ? -45 : torch ? 85 : bow ? 45 : -10));

            if (tool) pose.translate(3.6f, 3.6f, 0);
            else if (stick) pose.translate(1, 1, 0);
            else if (torch) pose.translate(0, 3, 0);
            else if (bow) pose.translate(2.1f, -2.1f, -1.45f);
            else pose.translate(0, -2.3f, -0.65f);
            pose.scale(22, 22, 22);
            pose.translate(0, -0.125f, 0);
        }
        renderer.render(stack, context, false, pose, buffers, light, overlay, model);
    }
}
