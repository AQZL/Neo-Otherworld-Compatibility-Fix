package com.tensura_tno.client.race;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumMap;
import java.util.Locale;

final class InsectLimbAnimation {
    enum Motion {
        IDLE, WALK, RUN, SNEAK, SNEAK_WALK, JUMP, SWIM, FLY, EAT, THREAT, GUARD,
        PINCH(16.2), STING(23), SLASH(16.8), CAPTURE(20.8), SMASH(19.2), CHARGE(20.8);

        final double swingTicks;
        Motion() { this(0); }
        Motion(double ticks) { swingTicks = ticks; }

        double swingFrame(int swingTime, float partial, int duration) {
            double progress = (swingTime + (double) partial) / Math.max(1, duration);
            return swingTicks * Math.clamp(progress, 0, .9999);
        }
    }

    enum Rig {
        SCORPION_BODY("scorpion_entity", Motion.PINCH, Motion.STING),
        SCORPION("scorpion_player", Motion.PINCH, Motion.STING),
        MANTIS("mantis_player", Motion.SLASH, Motion.CAPTURE),
        BEETLE("beetle_player", Motion.SMASH, Motion.CHARGE);

        final String name;
        final Motion primary, special;
        final boolean winged;
        final EnumMap<Motion, RawAnimation> clips = new EnumMap<>(Motion.class);

        Rig(String name, Motion primary, Motion special) {
            this.name = name;
            this.primary = primary;
            this.special = special;
            winged = primary != Motion.PINCH;
            for (var motion : Motion.values()) {
                boolean available = switch (motion) {
                    case THREAT -> !winged;
                    case SNEAK_WALK, GUARD, FLY -> winged;
                    default -> motion.swingTicks == 0 || motion == primary || motion == special;
                };
                if (available) clips.put(motion, RawAnimation.begin().thenPlay(key(motion)));
            }
        }

        String key(Motion motion) {
            return "animation." + name + (winged ? ".accessory_" : ".") + motion.name().toLowerCase(Locale.ROOT);
        }

        Motion attack(boolean crouching, boolean sprinting) {
            return (this == BEETLE ? sprinting : crouching) ? special : primary;
        }

        Motion ground(boolean crouching, boolean moving, boolean sprinting) {
            if (crouching && !moving) return Motion.SNEAK;
            if (!moving) return Motion.IDLE;
            if (crouching) return winged ? Motion.SNEAK_WALK : Motion.WALK;
            return sprinting ? Motion.RUN : Motion.WALK;
        }
    }

    private final Player player;
    private final Rig rig;
    private final InsectFlight flight = InsectFlight.withWingFold();
    private Motion movement = Motion.IDLE, action;
    private int lastSwing = -1, jumpEnd, lastTick = -1;
    private float partialTick;
    private boolean inAir;

    InsectLimbAnimation(Player player, Rig rig) {
        this.player = player;
        this.rig = rig;
    }

    <T extends RacePlayerAnimatable> void register(T owner, AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(owner, "movement", 1, this::move));
        controllers.add(new AnimationController<T>(owner, "action", 0, this::act) {
            @Override protected double adjustTick(double tick) {
                double elapsed = super.adjustTick(tick);

                if (action != null && action.swingTicks > 0 && getAnimationState() == State.RUNNING) {
                    return action.swingFrame(player.swingTime, partialTick, player.getCurrentSwingDuration());
                }

                if (action == Motion.GUARD) return Math.min(13, elapsed);
                if (action == Motion.THREAT) return Math.min(18, elapsed);
                return elapsed;
            }
        });
    }

    boolean mirrorArms() {
        return action == Motion.EAT && BipedRaceAnimatable.armFor(player.getMainArm(), player.getUsedItemHand()) == HumanoidArm.LEFT;
    }

    private boolean resting() {
        return player.isDeadOrDying() || player.isSleeping() || RaceModelPreview.insect(player) != null;
    }

    private PlayState move(AnimationState<?> state) {
        partialTick = state.getPartialTick();
        int tick = player.tickCount;
        boolean air = RacePlayerAnimatable.airborne(player);
        boolean jump = air && (!inAir || tick - lastTick > 3) && player.getY() > player.yOld;
        inAir = air;
        lastTick = tick;
        flight.update(player);
        boolean crouching = player.isCrouching() || player.isVisuallyCrawling();
        boolean climb = player.onClimbable();
        double dy = player.getY() - player.yOld;
        if (resting() || player.isPassenger()) movement = Motion.IDLE;
        else if (player.isSwimming() || (player.isInWaterOrBubble() && !player.onGround())) movement = Motion.SWIM;
        else if (climb) movement = Motion.WALK;
        else if (flight.flying()) movement = rig.winged ? Motion.FLY : Motion.IDLE;
        else if (jump) {
            state.resetCurrentAnimation();
            jumpEnd = tick + (rig.winged ? 17 : 18);
            movement = Motion.JUMP;
        } else if (movement != Motion.JUMP || tick >= jumpEnd || (!air && !player.onGround())) {
            movement = air ? Motion.IDLE : rig.ground(crouching, RacePlayerAnimatable.moving(player), player.isSprinting());
        }
        var clip = rig.clips.get(movement);
        var controller = state.getController();
        double speed = 1;
        if (climb && movement == Motion.WALK) {
            speed = MouthItemPlayer.climbSpeed(state.isCurrentAnimation(clip), controller.getAnimationState(), dy);
        } else if (movement == Motion.RUN || movement == Motion.WALK || movement == Motion.SNEAK_WALK) {
            double stride = movement == Motion.RUN ? .28 : movement == Motion.SNEAK_WALK ? .065 : .17;
            speed = Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld) / stride, .4, 2.5);
        }
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(clip);
    }

    private PlayState act(AnimationState<?> state) {
        var controller = state.getController();
        Motion previous = action;
        action = null;
        if (!resting()) {
            if (player.isUsingItem()) {
                action = switch (player.getUseItem().getUseAnimation()) {
                    case EAT, DRINK -> Motion.EAT;
                    case BLOCK -> rig.winged ? Motion.GUARD : Motion.THREAT;
                    default -> null;
                };
            } else if (player.swinging) {
                if (previous == null || previous.swingTicks == 0 || player.swingTime < lastSwing) {
                    controller.forceAnimationReset();
                    action = rig.attack(player.isCrouching(), player.isSprinting());
                } else action = previous;
            }
        }
        lastSwing = player.swingTime;
        if (action == null) {
            if (previous != null) controller.forceAnimationReset();
            return PlayState.STOP;
        }
        return state.setAndContinue(rig.clips.get(action));
    }
}
