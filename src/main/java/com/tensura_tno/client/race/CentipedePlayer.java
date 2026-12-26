package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

final class CentipedePlayer extends MouthItemPlayer {
    private static final Map<Player, CentipedePlayer> PLAYERS = new IdentityHashMap<>();
    private final InsectFlight flight = InsectFlight.glidingOnly();
    private Motion current = Motion.IDLE;
    private int lastTick = -1, sprintStart = -1, releaseEnd, lastSwing = -1, lastHurt;

    private CentipedePlayer(Player player) { super(player); }
    static CentipedePlayer get(Player player) { return PLAYERS.computeIfAbsent(player, CentipedePlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, SNEAK_WALK, WALK_BACK, CHARGE, CLIMB, SNEAK, SWIM, ALERT, GUARD,
        SIT, SLEEP, RIDE, EAT, MINE, USE_ITEM, WAVE(32.8), ATTACK(15.2), BITE(8.8), BREATH,
        TAIL_SWEEP(24.8), TAIL_PINCH(20.8), BOW, HURT, JUMP, FALL, LAND, GLIDE, BOW_RELEASE, DEAD;

        final String key = "animation.centipede_entity." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip = RawAnimation.begin().thenPlay(key);
        final double swingTicks;

        Motion() { this(0); }
        Motion(double swingTicks) { this.swingTicks = swingTicks; }

        static Motion attack(boolean crouching, boolean sprinting, boolean emptyHand) {
            if (crouching) return TAIL_PINCH;
            if (sprinting) return TAIL_SWEEP;
            return emptyHand ? BITE : ATTACK;
        }

        static Motion use(UseAnim use) {
            return switch (use) {
                case EAT, DRINK -> EAT;
                case BLOCK -> GUARD;
                case BOW, CROSSBOW -> BOW;
                case TOOT_HORN -> BREATH;
                default -> USE_ITEM;
            };
        }

        static Motion ground(boolean crouching, boolean moving, boolean sprinting, boolean carrying,
                             boolean backwards, int sprintTicks) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            if (!moving) return carrying ? ALERT : IDLE;
            if (backwards) return WALK_BACK;
            if (!sprinting) return WALK;
            return sprintTicks >= 8 ? CHARGE : RUN;
        }
    }

    @Override ItemStack heldItem() {
        return RaceModelPreview.insect(player) == null ? super.heldItem() : ItemStack.EMPTY;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "centipede", 1, this::animate));
    }

    private Motion swing(boolean crouching) {
        var client = Minecraft.getInstance();
        if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) return Motion.MINE;

        if (lastSwing >= 0 && player.swingTime >= lastSwing) return current;
        var hand = player.swingingArm == null ? InteractionHand.MAIN_HAND : player.swingingArm;
        boolean empty = player.getItemInHand(hand).isEmpty();
        if (empty && hand == InteractionHand.OFF_HAND) return Motion.WAVE;
        return Motion.attack(crouching, player.isSprinting(), empty);
    }

    private Motion motion() {
        if (RaceModelPreview.insect(player) == InsectPreview.CENTIPEDE) return Motion.IDLE;
        int tick = player.tickCount;
        boolean continuous = lastTick >= 0 && tick >= lastTick && tick - lastTick <= 3;
        lastTick = tick;
        if (!continuous) lastSwing = -1;
        var air = flight.update(player);
        boolean moving = moving(player);
        boolean crouching = player.isCrouching() || player.isVisuallyCrawling();
        if (!moving || !player.isSprinting() || crouching || !player.onGround() || air != null) sprintStart = -1;
        else if (!continuous || sprintStart < 0) sprintStart = tick;

        if (player.isDeadOrDying()) return Motion.DEAD;
        if (player.isSleeping()) return Motion.SLEEP;
        if (shouldSit(player)) return player.getVehicle() instanceof Boat || player.getVehicle() instanceof AbstractMinecart
                ? Motion.SIT : Motion.RIDE;
        if (player.hurtTime > 1) return Motion.HURT;
        if (player.isUsingItem()) return Motion.use(player.getUseItem().getUseAnimation());
        var held = heldItem();
        if (charged(held)) return Motion.BOW;
        if (continuous && (current == Motion.BOW || current == Motion.BOW_RELEASE)
                && Motion.use(held.getUseAnimation()) == Motion.BOW) {
            if (current == Motion.BOW) releaseEnd = tick + 9;
            if (tick < releaseEnd) return Motion.BOW_RELEASE;
        }
        if (player.swinging) return swing(crouching);
        if (player.onClimbable()) return Motion.CLIMB;
        if (player.isInWaterOrBubble() && (!player.onGround() || player.isSwimming())) return Motion.SWIM;
        if (air != null) return switch (air) {
            case JUMP -> Motion.JUMP;
            case FALL -> Motion.FALL;
            case LAND, TOUCHDOWN -> Motion.LAND;
            case TAKEOFF, FLY, HOVER -> Motion.GLIDE;
        };
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        double forward = (player.getZ() - player.zOld) * Mth.cos(yaw) - (player.getX() - player.xOld) * Mth.sin(yaw);
        return Motion.ground(crouching, moving, player.isSprinting(), !held.isEmpty(), forward < -0.01,
                sprintStart < 0 ? 0 : tick - sprintStart);
    }

    private PlayState animate(AnimationState<CentipedePlayer> state) {
        current = motion();
        var controller = state.getController();
        int swing = current.swingTicks > 0 ? player.swingTime : -1;
        if ((swing >= 0 && (lastSwing < 0 || swing < lastSwing))
                || (current == Motion.HURT && player.hurtTime > lastHurt)) controller.forceAnimationReset();
        lastSwing = swing;
        lastHurt = player.hurtTime;
        double speed = switch (current) {
            case WALK, WALK_BACK, RUN, CHARGE, SNEAK_WALK -> {
                double stride = switch (current) {
                    case RUN, CHARGE -> 0.28;
                    case SNEAK_WALK -> 0.065;
                    default -> 0.17;
                };
                yield Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld) / stride, 0.5, 2.5);
            }
            case ATTACK, BITE, TAIL_SWEEP, TAIL_PINCH, WAVE -> Mth.clamp(current.swingTicks
                    / Math.max(1, player.getCurrentSwingDuration()), 0.5, 6);
            case CLIMB -> climbSpeed(state, current.clip);
            case DEAD -> 1.5;
            default -> 1;
        };
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(current.clip);
    }
}
