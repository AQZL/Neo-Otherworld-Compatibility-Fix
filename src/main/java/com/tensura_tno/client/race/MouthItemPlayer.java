package com.tensura_tno.client.race;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;

abstract class MouthItemPlayer extends RacePlayerAnimatable {
    MouthItemPlayer(Player player) { super(player); }

    final double climbSpeed(AnimationState<?> state, RawAnimation climb) {
        return climbSpeed(state.isCurrentAnimation(climb), state.getController().getAnimationState(),
                player.getY() - player.yOld);
    }

    static double climbSpeed(boolean currentClip, AnimationController.State state, double dy) {
        return currentClip && state == AnimationController.State.RUNNING && Math.abs(dy) < 0.001 ? 0 : 1;
    }

    static boolean charged(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
    }

    static float sweepAngle(boolean left, float progress) {
        float arc = 36 * Mth.sin(2 * Mth.PI * progress) * Mth.sin(Mth.PI * progress);
        return left ? 180 - arc : arc;
    }

    InteractionHand heldHand() {
        if (player.isUsingItem()) return player.getUsedItemHand();
        if (player.swinging && player.swingingArm != null && !player.getItemInHand(player.swingingArm).isEmpty())
            return player.swingingArm;
        var main = player.getMainHandItem();
        var off = player.getOffhandItem();
        return main.isEmpty() || (!charged(main) && charged(off)) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    ItemStack itemForBone(String bone) {
        return "mouth_item".equals(bone) ? heldItem() : ItemStack.EMPTY;
    }

    ItemStack heldItem() {
        if (player.isSleeping()) return ItemStack.EMPTY;
        return player.isUsingItem() ? player.getUseItem() : player.getItemInHand(heldHand());
    }
}
