package com.tensura_tno.client.race;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

final class DirewolfPlayer extends MouthItemPlayer {
    private static final Map<Player, DirewolfPlayer> PLAYERS = new IdentityHashMap<>();
    private int lastTick = -1, levelTicks, landEnd, lastSwing = -1;
    private boolean wasAirborne;

    private DirewolfPlayer(Player player) { super(player); }
    static DirewolfPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, DirewolfPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, SNEAK, SNEAK_WALK, JUMP, FALL, LAND, CLIMB, IDLE_SWIM, SWIM,
        HOVER, FLY, GLIDE, RIDE, SIT, SLEEP, EAT(true), BITE, ATTACK, ATTACK_LEFT, MINE, MINE_LEFT,
        BOW, CROSSBOW, SHIELD, THROW, USE, HURT;

        final String key = "animation.direwolf_player." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip;

        Motion() { this(false); }
        Motion(boolean repeat) {
            clip = repeat ? RawAnimation.begin().thenLoop(key) : RawAnimation.begin().thenPlay(key);
        }

        static Motion ground(boolean crouching, boolean moving, boolean sprinting) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            return !moving ? IDLE : sprinting ? RUN : WALK;
        }

        static Motion use(UseAnim use) {
            return switch (use) {
                case EAT, DRINK -> EAT;
                case BOW -> BOW;
                case CROSSBOW -> CROSSBOW;
                case BLOCK -> SHIELD;
                case SPEAR -> THROW;
                default -> USE;
            };
        }
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 2, this::move));
        controllers.add(new AnimationController<>(this, "interaction", 1, this::act));
    }

    private PlayState move(AnimationState<DirewolfPlayer> state) {
        double dy = player.getY() - player.yOld;
        boolean moving = moving(player);
        boolean air = airborne(player);
        int tick = player.tickCount;
        if (lastTick != tick) {
            if (tick < lastTick || tick - lastTick > 3) {
                wasAirborne = false;
                levelTicks = landEnd = 0;
            }

            levelTicks = air && player != Minecraft.getInstance().player && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
            if (wasAirborne && player.onGround()) landEnd = tick + 7;
            if (!player.onGround() || moving) landEnd = 0;
            wasAirborne = air || player.isFallFlying() || player.getAbilities().flying;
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
        else if (player.getAbilities().flying || levelTicks >= 5)
            motion = moving || Math.abs(dy) > 0.04 ? Motion.FLY : Motion.HOVER;
        else if (air) motion = dy > 0 ? Motion.JUMP : Motion.FALL;
        else if (tick < landEnd) motion = Motion.LAND;
        else motion = Motion.ground(player.isCrouching() || player.isVisuallyCrawling(), moving, player.isSprinting());

        double speed = switch (motion) {
            case WALK, RUN, SNEAK_WALK -> Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld)
                    / (motion == Motion.RUN ? 0.28 : motion == Motion.WALK ? 0.17 : 0.065), 0.55, 2.5);
            case CLIMB -> Math.abs(dy) < 0.001 ? 0 : 1;
            default -> 1;
        };
        state.getController().setAnimationSpeed(speed);
        return state.setAndContinue(motion.clip);
    }

    private PlayState act(AnimationState<DirewolfPlayer> state) {
        var controller = state.getController();
        Motion action = null;
        int swing = -1;
        double speed = 1;
        if (!player.isDeadOrDying() && !player.isSleeping()) {
            if (player.isUsingItem()) action = Motion.use(player.getUseItem().getUseAnimation());
            else if (player.swinging) {
                var client = Minecraft.getInstance();
                boolean left = BipedRaceAnimatable.armFor(player.getMainArm(), player.swingingArm) == HumanoidArm.LEFT;
                if (player == client.player && client.gameMode != null && client.gameMode.isDestroying()) {
                    action = left ? Motion.MINE_LEFT : Motion.MINE;
                } else {
                    boolean unarmed = player.swingingArm != null && player.getItemInHand(player.swingingArm).isEmpty();
                    action = unarmed ? Motion.BITE : left ? Motion.ATTACK_LEFT : Motion.ATTACK;
                    swing = player.swingTime;
                    if (lastSwing < 0 || swing < lastSwing) controller.forceAnimationReset();
                    speed = Mth.clamp((action == Motion.BITE ? 6.0 : 8.0) / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
                }
            } else if (charged(heldItem())) action = Motion.CROSSBOW;
            else if (player.hurtTime > 0) action = Motion.HURT;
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
