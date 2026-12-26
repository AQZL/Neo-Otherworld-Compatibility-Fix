package com.tensura_tno.client.race;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationProcessor;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.HashMap;
import java.util.Map;

abstract class BipedRaceAnimatable extends RacePlayerAnimatable {
    private final String prefix;
    private final boolean lizard;
    private final Map<String, RawAnimation> clips = new HashMap<>();
    private int lastSwing = -1;
    private HumanoidArm activeArm;
    private UseAnim use = UseAnim.NONE;
    private boolean attacking;
    private boolean aiming;

    BipedRaceAnimatable(Player p, String race) {
        super(p);
        prefix = "animation." + race + ".";
        lizard = race.equals("lizardman");
    }

    @Override
    public final void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 2, this::movement));
        controllers.add(new AnimationController<>(this, "arms", 0, this::action));
    }

    private RawAnimation clip(String name) {
        return clips.computeIfAbsent(name, key -> RawAnimation.begin().thenPlay(prefix + key));
    }

    private PlayState movement(AnimationState<BipedRaceAnimatable> state) {
        boolean moving = moving(player);
        double speed = 1;
        String name;
        if (player.isSleeping() || player.isDeadOrDying()) name = "idle";
        else if (shouldSit(player)) name = "sit";
        else if (player.isFallFlying() || player.isAutoSpinAttack()) name = "glide";
        else if (player.isVisuallySwimming()) {
            if (player.isInWaterOrBubble()) {
                name = "swim";
                if (player.isSprinting()) speed = 1.3;
            } else {
                name = moving ? "crawl" : "prone";
            }
        } else if (player.onClimbable()) {
            double vertical = Math.abs(player.getY() - player.yOld);
            name = vertical < 0.001 ? "climb_idle" : "climb";
            if (vertical >= 0.001) speed = Mth.clamp(vertical * 6, 0.4, 1.5);
        } else if (player.getAbilities().flying) {
            name = lizard ? (moving ? "fly" : "idle_fly") : "fall";
        } else if (airborne(player)) name = player.getY() > player.yOld ? "jump" : "fall";
        else if (player.isCrouching() || player.isShiftKeyDown()) name = moving ? "crouch_walk" : "new";
        else if (moving) name = player.isSprinting() ? "run" : "walk";
        else name = "idle";
        state.getController().setAnimationSpeed(speed);
        return state.setAndContinue(clip(name));
    }

    static HumanoidArm armFor(HumanoidArm main, InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND ? main.getOpposite() : main;
    }

    private PlayState action(AnimationState<BipedRaceAnimatable> state) {
        var ctrl = state.getController();
        activeArm = null;
        attacking = aiming = false;
        use = UseAnim.NONE;
        String name = null;
        double speed = 1;
        if (!player.isSleeping() && !player.isDeadOrDying()) {
            if (player.isUsingItem()) {
                ItemStack stack = player.getUseItem();
                activeArm = armFor(player.getMainArm(), player.getUsedItemHand());
                use = stack.getUseAnimation();
                switch (use) {
                    case BLOCK -> name = "shield";
                    case SPEAR -> name = "spear";
                    case CROSSBOW -> {
                        name = "crossbow";
                        speed = 25.0 / Math.max(1, CrossbowItem.getChargeDuration(stack, player));
                    }
                    case BOW -> aiming = true;
                    case EAT, DRINK, SPYGLASS, TOOT_HORN, BRUSH -> { }
                    default -> activeArm = null;
                }
            } else if (player.swinging) {
                activeArm = armFor(player.getMainArm(), player.swingingArm);
                attacking = true;
                name = "attack";
                if (lastSwing < 0 || player.swingTime < lastSwing) ctrl.forceAnimationReset();
                speed = 7.5 / Math.max(1, player.getCurrentSwingDuration());
            } else if (charged(player.getMainHandItem()) || charged(player.getOffhandItem())) {
                activeArm = charged(player.getMainHandItem()) ? player.getMainArm() : player.getMainArm().getOpposite();
                aiming = true;
            }
        }
        lastSwing = attacking ? player.swingTime : -1;
        if (name == null) {
            ctrl.forceAnimationReset();
            return PlayState.STOP;
        }
        ctrl.setAnimationSpeed(speed);
        boolean mirrored = (activeArm == HumanoidArm.LEFT) != name.equals("shield");
        return state.setAndContinue(clip(mirrored ? name + "_mirror" : name));
    }

    private static boolean charged(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
    }

    void applyPose(AnimationProcessor<?> bones, float partial) {
        if (player.isSleeping() || player.isDeadOrDying()) return;
        boolean prone = player.isVisuallySwimming() || player.isFallFlying() || player.isAutoSpinAttack();
        float yaw = -Mth.clamp(headYaw(player, partial), -75, 75) * Mth.DEG_TO_RAD;
        float pitch = -player.getViewXRot(partial) * Mth.DEG_TO_RAD;
        if (prone) pitch = 1.32f;
        else if (!lizard && player.isCrouching()) pitch += 20 * Mth.DEG_TO_RAD;
        GeoBone head = bones.getBone("head");
        if (head != null) {
            head.updateRotation(head.getRotX() + pitch, yaw, head.getRotZ());
            head.resetStateChanges();
        }
        if (activeArm == null) return;
        boolean left = activeArm == HumanoidArm.LEFT;
        boolean twoHands = aiming || use == UseAnim.CROSSBOW;

        for (int i = 0; i < (twoHands ? 2 : 1); i++) {
            boolean leftSide = i == 0 ? left : !left;
            GeoBone shoulder = bones.getBone(lizard ? (leftSide ? "leftArm" : "rightArm")
                    : (leftSide ? "LeftArm" : "RightArm"));
            GeoBone arm = bones.getBone(lizard ? (leftSide ? "MiscLA" : "MiscRA")
                    : (leftSide ? "MiscLeftArm" : "MiscRightArm"));
            if (arm == null || shoulder == null) continue;
            int side = leftSide ? -1 : 1;
            float lift = prone ? Mth.HALF_PI : 0;
            if (attacking) lift = Mth.lerp(Mth.sin(player.getAttackAnim(partial) * Mth.PI), shoulder.getRotX(), lift);
            shoulder.updateRotation(lift, 0, 0);
            shoulder.resetStateChanges();
            float look = prone ? 0 : pitch;
            if (aiming) {
                float angle = use == UseAnim.BOW ? 0.1f : 0.3f;
                arm.updateRotation(Mth.HALF_PI + look - (use == UseAnim.BOW ? 0 : 0.14f),
                        yaw + side * (i == 0 ? angle : 0.57f), 0);
            } else {
                switch (use) {
                    case EAT, DRINK, TOOT_HORN -> arm.updateRotation(1.35f + look * 0.45f
                            + 0.08f * Mth.sin((player.tickCount + partial) * 1.6f), side * 0.5f, 0);
                    case SPYGLASS -> arm.updateRotation(1.92f + look, side * 0.38f + yaw, 0);
                    case BRUSH -> arm.updateRotation(0.86f + 0.27f * Mth.sin(player.getTicksUsingItem() + partial), side * 0.2f, 0);
                    case SPEAR -> arm.setRotX(arm.getRotX() + look * 0.5f);
                    default -> { }
                }
            }

            arm.resetStateChanges();
        }
    }
}
