package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

final class BeePlayer extends MouthItemPlayer {
    private static final Map<Player, BeePlayer> PLAYERS = new IdentityHashMap<>();
    private final InsectFlight flight = InsectFlight.bee();
    private Motion current = Motion.IDLE;
    private int lastSwing = -1, lastHurt;

    private BeePlayer(Player player) { super(player); }
    static BeePlayer get(Player player) { return PLAYERS.computeIfAbsent(player, BeePlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, SNEAK_WALK, CLIMB, HOVER, FLY, TAKEOFF, LAND, STING, SNEAK, SIT, SLEEP,
        ALERT, JUMP, FALL, SWIM, ATTACK, EAT, NECTAR, MINE, HURT, DEAD;

        final String key = "animation.bee_entity." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip = RawAnimation.begin().thenPlay(key);

        static Motion ground(boolean crouching, boolean moving, boolean sprinting, boolean carrying) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            if (!moving) return carrying ? ALERT : IDLE;
            return sprinting ? RUN : WALK;
        }
    }

    boolean hasFlightLift() {
        return switch (current) {
            case TAKEOFF, LAND, HOVER, FLY, STING -> true;
            default -> false;
        };
    }

    @Override ItemStack heldItem() {
        return RaceModelPreview.insect(player) == null ? super.heldItem() : ItemStack.EMPTY;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bee", 1, this::animate));
    }

    private Motion motion() {
        if (RaceModelPreview.insect(player) == InsectPreview.BEE) return Motion.IDLE;
        var air = flight.update(player);
        if (player.isDeadOrDying()) return Motion.DEAD;
        if (player.isSleeping()) return Motion.SLEEP;
        if (shouldSit(player)) return Motion.SIT;
        if (player.hurtTime > 1) return Motion.HURT;
        if (player.isUsingItem()) {
            var stack = player.getUseItem();
            if (stack.is(Items.HONEY_BOTTLE)) return Motion.NECTAR;
            var use = stack.getUseAnimation();
            if (use == UseAnim.EAT || use == UseAnim.DRINK) return Motion.EAT;
        } else if (player.swinging) {
            var client = Minecraft.getInstance();
            if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) return Motion.MINE;
            return flight.flying() && heldItem().isEmpty() ? Motion.STING : Motion.ATTACK;
        }
        if (player.onClimbable()) return Motion.CLIMB;
        if (player.isInWaterOrBubble() && (!player.onGround() || player.isSwimming())) return Motion.SWIM;
        if (air != null) return switch (air) {
            case JUMP -> Motion.JUMP;
            case FALL -> Motion.FALL;
            case TAKEOFF -> Motion.TAKEOFF;
            case HOVER -> Motion.HOVER;
            case FLY -> Motion.FLY;
            case LAND, TOUCHDOWN -> Motion.LAND;
        };
        return Motion.ground(player.isCrouching() || player.isVisuallyCrawling(), moving(player), player.isSprinting(),
                !heldItem().isEmpty());
    }

    private PlayState animate(AnimationState<BeePlayer> state) {
        current = motion();
        var controller = state.getController();
        int swing = current == Motion.ATTACK || current == Motion.STING ? player.swingTime : -1;
        if ((swing >= 0 && (lastSwing < 0 || swing < lastSwing))
                || (current == Motion.HURT && player.hurtTime > lastHurt)) controller.forceAnimationReset();
        lastSwing = swing;
        lastHurt = player.hurtTime;
        double speed = switch (current) {
            case WALK, RUN, SNEAK_WALK -> {
                double stride = current == Motion.RUN ? 0.28 : current == Motion.SNEAK_WALK ? 0.065 : 0.17;
                yield Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld) / stride, 0.5, 2.5);
            }
            case STING, ATTACK -> Mth.clamp((current == Motion.STING ? 17.2 : 12)
                    / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
            case CLIMB -> climbSpeed(state, current.clip);
            case DEAD -> 1.3;
            default -> 1;
        };
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(current.clip);
    }
}
