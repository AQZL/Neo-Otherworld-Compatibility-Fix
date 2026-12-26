package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

abstract class WingedInsectPlayer extends MouthItemPlayer {
    private final InsectFlight flight = InsectFlight.withWingFold();
    private final InsectPreview preview;
    private final Map<Motion, RawAnimation> clips;
    private Motion current = Motion.IDLE;
    private int lastSwing = -1, lastHurt;
    private int sprintStart = -1, lastRun = -1;

    WingedInsectPlayer(Player player, InsectPreview preview, Map<Motion, RawAnimation> clips) {
        super(player);
        this.preview = preview;
        this.clips = clips;
    }

    enum Motion {
        IDLE, WALK, RUN, SNEAK_WALK, CLIMB, HOVER, FLY, TAKEOFF, LAND, TOUCHDOWN, SNEAK, SIT, SLEEP,
        ALERT, JUMP, FALL, SWIM, CHARGE, GUARD, EAT, MINE, HURT, DEAD,
        ATTACK(16), PINCER(12.8), CAPTURE(18.4), SLASH(19.2);

        final double swingTicks;

        Motion() { this(0); }
        Motion(double swingTicks) { this.swingTicks = swingTicks; }

        String key(InsectPreview preview) {
            return "animation." + preview.species.getPath() + "_entity." + name().toLowerCase(Locale.ROOT);
        }

        static Motion ground(boolean crouching, boolean moving, boolean sprinting, boolean carrying, int sprintTicks) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            if (!moving) return carrying ? ALERT : IDLE;
            if (!sprinting) return WALK;
            return sprintTicks >= 8 ? CHARGE : RUN;
        }
    }

    static Map<Motion, RawAnimation> clips(InsectPreview species, Motion... strikes) {
        var result = new EnumMap<Motion, RawAnimation>(Motion.class);
        for (Motion motion : Motion.values()) {
            if (motion.swingTicks == 0) result.put(motion, RawAnimation.begin().thenPlay(motion.key(species)));
        }
        for (Motion strike : strikes) result.put(strike, RawAnimation.begin().thenPlay(strike.key(species)));
        return result;
    }

    abstract Motion strike();

    boolean hasFlightLift() {
        return switch (current) {
            case TAKEOFF, TOUCHDOWN, HOVER, FLY -> true;
            default -> false;
        };
    }

    @Override ItemStack heldItem() {
        return RaceModelPreview.insect(player) == null ? super.heldItem() : ItemStack.EMPTY;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, preview.species.getPath(), 1, this::animate));
    }

    private Motion motion() {
        if (RaceModelPreview.insect(player) == preview) return Motion.IDLE;
        var air = flight.update(player);
        boolean moving = moving(player);
        boolean crouching = player.isCrouching() || player.isVisuallyCrawling();
        int tick = player.tickCount;
        if (air != null || !moving || !player.isSprinting() || crouching || !player.onGround()) {
            sprintStart = -1;
        } else {
            if (sprintStart < 0 || tick < lastRun || tick - lastRun > 3) sprintStart = tick;
            lastRun = tick;
        }
        if (player.isDeadOrDying()) return Motion.DEAD;
        if (player.isSleeping()) return Motion.SLEEP;
        if (shouldSit(player)) return Motion.SIT;
        if (player.hurtTime > 1) return Motion.HURT;
        if (player.isUsingItem()) {
            var use = player.getUseItem().getUseAnimation();
            if (use == UseAnim.BLOCK) return Motion.GUARD;
            if (use == UseAnim.EAT || use == UseAnim.DRINK) return Motion.EAT;
        } else if (player.swinging) {
            var client = Minecraft.getInstance();
            if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) return Motion.MINE;
            return strike();
        }
        if (player.onClimbable()) return Motion.CLIMB;
        if (player.isInWaterOrBubble() && (!player.onGround() || player.isSwimming())) return Motion.SWIM;
        if (air != null) return switch (air) {
            case JUMP -> Motion.JUMP;
            case FALL -> Motion.FALL;
            case TAKEOFF -> Motion.TAKEOFF;
            case HOVER -> Motion.HOVER;
            case FLY -> Motion.FLY;
            case LAND -> Motion.LAND;
            case TOUCHDOWN -> Motion.TOUCHDOWN;
        };
        return Motion.ground(crouching, moving, player.isSprinting(), !heldItem().isEmpty(),
                sprintStart < 0 ? 0 : tick - sprintStart);
    }

    private PlayState animate(AnimationState<WingedInsectPlayer> state) {
        current = motion();
        var controller = state.getController();
        int swing = current.swingTicks > 0 ? player.swingTime : -1;
        if ((swing >= 0 && (lastSwing < 0 || swing < lastSwing))
                || (current == Motion.HURT && player.hurtTime > lastHurt)) controller.forceAnimationReset();
        lastSwing = swing;
        lastHurt = player.hurtTime;
        double speed = switch (current) {
            case WALK, RUN, CHARGE, SNEAK_WALK -> {
                double stride = switch (current) {
                    case RUN, CHARGE -> 0.28;
                    case SNEAK_WALK -> 0.065;
                    default -> 0.17;
                };
                yield Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld) / stride, 0.5, 2.5);
            }
            case ATTACK, PINCER, CAPTURE, SLASH -> Mth.clamp(current.swingTicks
                    / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
            case CLIMB -> climbSpeed(state, clips.get(current));
            case DEAD -> 1.3;
            default -> 1;
        };
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(clips.get(current));
    }
}
