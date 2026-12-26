package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Locale;

final class HarpyPlayer extends RacePlayerAnimatable {
    enum Motion {
        IDLE, WALK, RUN, SNEAK, SNEAK_WALK, JUMP, FALL, LAND, TAKEOFF, HOVER, FLY, GLIDE,
        DISPLAY, ATTACK, ATTACK_LEFT, MINE, USE, HURT, SIT, WAVE, EAT, SHIELD, BOW, CROSSBOW, THROW, RIDE;

        final String key = "animation.harpy_hands." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip = RawAnimation.begin().thenPlay(key);
    }

    private final Flight flight = new Flight();
    private int lastSwing = -1;
    private boolean mirrored;
    private Motion action;
    private Motion movement = Motion.IDLE;

    HarpyPlayer(Player player) { super(player); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 2, this::move));
        controllers.add(new AnimationController<>(this, "action", 1, this::act));
    }

    static final class Flight {
        private int lastTick = -1, takeoffEnd, landEnd, levelTicks;
        private boolean airborne, flying;
        private double lastDy;

        Motion select(int tick, boolean air, boolean grounded, boolean gliding, boolean powered,
                      boolean remote, boolean moving, double dy) {
            if (lastTick != tick) {
                boolean continuous = lastTick >= 0 && tick > lastTick && tick - lastTick <= 3;
                if (!continuous) {
                    levelTicks = takeoffEnd = landEnd = 0;
                    airborne = flying = false;
                }
                levelTicks = air && remote && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
                boolean next = air && (gliding || powered || levelTicks >= 5);

                if (next && continuous && (!flying || gliding && dy > 0.35 && dy - lastDy > 0.3)) {
                    takeoffEnd = tick + 13;
                }
                if (grounded && airborne) landEnd = tick + 13;
                if (!grounded || moving) landEnd = 0;
                if (!next) takeoffEnd = 0;
                airborne = air;
                flying = next;
                lastDy = dy;
                lastTick = tick;
            }
            if (!air) return grounded && !moving && tick < landEnd ? Motion.LAND : null;
            if (!flying) return dy > 0 ? Motion.JUMP : Motion.FALL;
            if (tick < takeoffEnd) return Motion.TAKEOFF;
            if (gliding) return dy > 0.08 ? Motion.FLY : Motion.GLIDE;
            return moving ? Motion.FLY : Motion.HOVER;
        }
    }

    private PlayState move(AnimationState<HarpyPlayer> state) {
        boolean moving = moving(player);
        boolean gliding = player.isFallFlying() && !player.isAutoSpinAttack();
        boolean ground = player.onGround() && !player.getAbilities().flying;
        boolean air = !ground && !player.isPassenger() && !player.onClimbable() && !player.isSleeping()
                && !player.isVisuallySwimming() && !player.isInWaterOrBubble() && !player.isInLava();
        Motion airborne = flight.select(player.tickCount, air, ground, gliding, player.getAbilities().flying,
                player != Minecraft.getInstance().player, moving, player.getY() - player.yOld);
        double speed = 1;
        if (player.isSleeping() || player.isDeadOrDying() || player.isVisuallySwimming() || player.isAutoSpinAttack()) {
            movement = Motion.IDLE;
        } else if (shouldSit(player)) {
            movement = player.getVehicle() instanceof Boat || player.getVehicle() instanceof AbstractMinecart
                    ? Motion.SIT : Motion.RIDE;
        } else if (airborne != null) {
            movement = airborne;
            if (movement == Motion.TAKEOFF) speed = 1.7;
            if (movement == Motion.JUMP) speed = 1.8;
            if (movement == Motion.LAND) speed = 1.25;
        } else if (player.isCrouching()) {
            movement = moving ? Motion.SNEAK_WALK : Motion.SNEAK;
        } else if (moving) {
            movement = player.isSprinting() ? Motion.RUN : Motion.WALK;
        } else {
            movement = Motion.IDLE;
        }
        state.getController().setAnimationSpeed(speed);
        return state.setAndContinue(movement.clip);
    }

    private PlayState act(AnimationState<HarpyPlayer> state) {
        var controller = state.getController();
        action = null;
        mirrored = false;

        if ((movement == Motion.IDLE || movement == Motion.WALK || movement == Motion.RUN)
                && !player.isSleeping() && !player.isDeadOrDying() && !player.isVisuallySwimming()
                && !player.isAutoSpinAttack()) {
            action = selectAction();
        }
        boolean swing = action == Motion.ATTACK || action == Motion.ATTACK_LEFT;
        if (swing && (lastSwing < 0 || player.swingTime < lastSwing)) controller.forceAnimationReset();
        lastSwing = swing ? player.swingTime : -1;
        if (action == null) {
            controller.forceAnimationReset();
            return PlayState.STOP;
        }
        double speed = swing ? 12.8 / Math.max(1, player.getCurrentSwingDuration() - 1) : 1;
        controller.setAnimationSpeed(Mth.clamp(speed, 0.5, 5));
        return state.setAndContinue(action.clip);
    }

    private Motion selectAction() {
        if (player.hurtTime > 0) return Motion.HURT;
        if (player.isUsingItem()) {
            boolean left = BipedRaceAnimatable.armFor(player.getMainArm(), player.getUsedItemHand()) == HumanoidArm.LEFT;
            var use = player.getUseItem().getUseAnimation();
            mirrored = left != (use == net.minecraft.world.item.UseAnim.BLOCK);
            return switch (use) {
                case EAT, DRINK -> Motion.EAT;
                case BLOCK -> Motion.SHIELD;
                case BOW -> Motion.BOW;
                case CROSSBOW -> Motion.CROSSBOW;
                case SPEAR -> Motion.THROW;
                case SPYGLASS, TOOT_HORN, BRUSH -> null;
                default -> Motion.USE;
            };
        }
        if (player.swinging) {
            boolean left = BipedRaceAnimatable.armFor(player.getMainArm(), player.swingingArm) == HumanoidArm.LEFT;
            Minecraft client = Minecraft.getInstance();
            if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) {
                mirrored = left;
                return Motion.MINE;
            }
            return left ? Motion.ATTACK_LEFT : Motion.ATTACK;
        }
        if (charged(player.getMainHandItem()) || charged(player.getOffhandItem())) {
            mirrored = (player.getMainArm() == HumanoidArm.LEFT) == charged(player.getMainHandItem());
            return Motion.CROSSBOW;
        }
        return null;
    }

    static boolean charged(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
    }

    Motion action() { return action; }
    boolean mirrored() { return action != null && mirrored; }
}
