package com.tensura_tno.client.race;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

public final class PlayerFoxSpiritAnimatable extends MouthItemPlayer {
    private static final float NORMAL_VISUAL_HEIGHT = 1.45F;
    private int lastTick = -1, levelTicks, landEnd, takeoffEnd, lastSwing = -1;
    private boolean wasAirborne, wasFlying;

    public PlayerFoxSpiritAnimatable(Player player) { super(player); }

    enum Motion {
        IDLE, WALK, RUN, SNEAK, SNEAK_WALK, JUMP, FALL, LAND, CLIMB, IDLE_SWIM, SWIM,
        TAKEOFF, HOVER, FLY, GLIDE, RIDE, SIT, SLEEP, EAT, ATTACK, ATTACK_LEFT, MINE, MINE_LEFT,
        BOW, CROSSBOW, SHIELD, THROW, USE, USE_LEFT, HURT, HOLD_ITEM, HOLD_ITEM_LEFT;

        final String key = "animation.spirit_fox." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip = RawAnimation.begin().thenPlay(key);

        static Motion ground(boolean crouching, boolean moving, boolean sprinting) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            return !moving ? IDLE : sprinting ? RUN : WALK;
        }

        static Motion use(UseAnim use, boolean left) {
            return switch (use) {
                case EAT, DRINK -> EAT;
                case BOW -> BOW;
                case CROSSBOW -> CROSSBOW;
                case BLOCK -> SHIELD;
                case SPEAR -> THROW;
                default -> left ? USE_LEFT : USE;
            };
        }
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 2, this::move));

        controllers.add(new AnimationController<>(this, "interaction", 1, this::act));
    }

    private PlayState move(AnimationState<PlayerFoxSpiritAnimatable> state) {
        double dy = player.getY() - player.yOld;
        boolean moving = moving(player);
        boolean air = airborne(player);
        int tick = player.tickCount;
        if (lastTick != tick) {
            boolean fresh = lastTick < 0 || tick < lastTick || tick - lastTick > 3;
            if (fresh) {
                wasAirborne = false;
                levelTicks = landEnd = takeoffEnd = 0;
            }

            levelTicks = air && player != Minecraft.getInstance().player && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
            if (wasAirborne && player.onGround()) landEnd = tick + 7;
            if (!player.onGround() || moving) landEnd = 0;
            boolean flying = player.getAbilities().flying || levelTicks >= 5;
            if (!fresh && !wasFlying && flying && player.getAbilities().flying) takeoffEnd = tick + 14;
            if (!flying) takeoffEnd = 0;
            wasFlying = flying;
            wasAirborne = air || player.isFallFlying() || flying;
            lastTick = tick;
        }
        Motion motion;
        if (player.isSleeping()) motion = Motion.SLEEP;
        else if (player.isDeadOrDying()) motion = Motion.IDLE;
        else if (shouldSit(player)) motion = player.getVehicle() instanceof Boat
                || player.getVehicle() instanceof AbstractMinecart ? Motion.SIT : Motion.RIDE;
        else if (player.isFallFlying() || player.isAutoSpinAttack()) motion = Motion.GLIDE;
        else if (player.onClimbable()) motion = Motion.CLIMB;
        else if (player.isInWaterOrBubble() && (!player.onGround() || player.isSwimming()))
            motion = moving || player.isSwimming() ? Motion.SWIM : Motion.IDLE_SWIM;
        else if (tick < takeoffEnd) motion = Motion.TAKEOFF;
        else if (wasFlying) motion = moving || Math.abs(dy) > 0.04 ? Motion.FLY : Motion.HOVER;
        else if (air) motion = dy > 0 ? Motion.JUMP : Motion.FALL;
        else if (tick < landEnd) motion = Motion.LAND;
        else {
            boolean crouching = player.isCrouching() || player.isVisuallyCrawling()
                    || player.isShiftKeyDown() || isUnderLowCeiling(player);
            motion = Motion.ground(crouching, moving, player.isSprinting());
        }

        double speed = switch (motion) {
            case WALK, RUN, SNEAK_WALK -> Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld)
                    / (motion == Motion.RUN ? 0.12 : motion == Motion.WALK ? 0.065 : 0.029), 0.55, 3.0);
            case JUMP -> 1.6;
            case CLIMB -> Math.abs(dy) < 0.001 ? 0 : 1;
            default -> 1;
        };
        state.getController().setAnimationSpeed(speed);
        return state.setAndContinue(motion.clip);
    }

    private static boolean isUnderLowCeiling(Player player) {
        if (player.level() == null) return false;
        AABB current = player.getBoundingBox();
        double requiredHeight = NORMAL_VISUAL_HEIGHT * player.getScale();
        if (current.getYsize() + 1.0E-4D >= requiredHeight) return false;

        AABB standingVisualBox = new AABB(
                current.minX, current.minY, current.minZ,
                current.maxX, current.minY + requiredHeight, current.maxZ)
                .deflate(1.0E-7D);
        return !player.level().noBlockCollision(player, standingVisualBox);
    }

    private PlayState act(AnimationState<PlayerFoxSpiritAnimatable> state) {
        var controller = state.getController();
        Motion action = null;
        int swing = -1;
        double speed = 1;
        if (!player.isDeadOrDying() && !player.isSleeping()) {
            boolean left = BipedRaceAnimatable.armFor(player.getMainArm(), heldHand()) == HumanoidArm.LEFT;
            if (player.isUsingItem()) {
                var stack = player.getUseItem();
                action = Motion.use(stack.getUseAnimation(), left);
                if (action == Motion.CROSSBOW) speed = 16.8 / Math.max(1, CrossbowItem.getChargeDuration(stack, player));
            } else if (player.swinging) {
                var client = Minecraft.getInstance();
                boolean swingLeft = BipedRaceAnimatable.armFor(player.getMainArm(), player.swingingArm) == HumanoidArm.LEFT;
                if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) {
                    action = swingLeft ? Motion.MINE_LEFT : Motion.MINE;
                } else {
                    action = swingLeft ? Motion.ATTACK_LEFT : Motion.ATTACK;
                    swing = player.swingTime;
                    if (lastSwing < 0 || swing < lastSwing) controller.forceAnimationReset();
                    speed = Mth.clamp(8.8 / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
                }
            } else if (player.hurtTime > 0) action = Motion.HURT;
            else if (charged(heldItem())) action = Motion.CROSSBOW;
            else if (!heldItem().isEmpty()) action = left ? Motion.HOLD_ITEM_LEFT : Motion.HOLD_ITEM;
        }
        lastSwing = swing;
        if (action == null) {
            state.resetCurrentAnimation();
            return PlayState.STOP;
        }
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(action.clip);
    }
}
