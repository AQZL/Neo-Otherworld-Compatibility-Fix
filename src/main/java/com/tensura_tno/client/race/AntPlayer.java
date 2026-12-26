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

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

final class AntPlayer extends MouthItemPlayer {
    private static final Map<Player, AntPlayer> PLAYERS = new IdentityHashMap<>();
    private int lastTick = -1, landEnd, lastSwing = -1, lastHurt;
    private boolean inAir;

    private AntPlayer(Player player) { super(player); }
    static AntPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, AntPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, SNEAK_WALK, CLIMB, SNEAK, ALERT, SIT, JUMP, FALL, LAND, SWIM,
        ATTACK, EAT, MINE, CARRY, HURT, DEATH;

        final String key = "animation.ant_entity." + name().toLowerCase(Locale.ROOT);
        final RawAnimation clip = RawAnimation.begin().thenPlay(key);

        static Motion ground(boolean crouching, boolean moving, boolean sprinting, boolean carrying) {
            if (crouching) return moving ? SNEAK_WALK : SNEAK;
            if (!moving) return carrying ? ALERT : IDLE;
            return sprinting ? RUN : carrying ? CARRY : WALK;
        }
    }

    @Override ItemStack heldItem() {
        return RaceModelPreview.insect(player) == null ? super.heldItem() : ItemStack.EMPTY;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "ant", 1, this::animate));
    }

    private Motion motion() {
        if (RaceModelPreview.insect(player) == InsectPreview.ANT) return Motion.IDLE;
        boolean moving = moving(player);
        boolean air = airborne(player);
        int tick = player.tickCount;
        if (tick != lastTick) {
            if (tick < lastTick || tick - lastTick > 3) inAir = false;
            if (inAir && player.onGround()) landEnd = tick + 7;
            if (!player.onGround() || moving) landEnd = 0;
            inAir = air || player.isFallFlying();
            lastTick = tick;
        }
        if (player.isDeadOrDying()) return Motion.DEATH;
        if (player.isSleeping() || shouldSit(player)) return Motion.SIT;
        if (player.hurtTime > 1) return Motion.HURT;
        if (player.isUsingItem()) {
            var use = player.getUseItem().getUseAnimation();
            if (use == UseAnim.EAT || use == UseAnim.DRINK) return Motion.EAT;
        } else if (player.swinging) {
            var client = Minecraft.getInstance();
            return player == client.player && client.gameMode != null && client.gameMode.isDestroying()
                    ? Motion.MINE : Motion.ATTACK;
        }
        if (player.onClimbable()) return Motion.CLIMB;
        if (player.isInWaterOrBubble() && (!player.onGround() || player.isSwimming())) return Motion.SWIM;
        if (player.isFallFlying() || player.isAutoSpinAttack() || player.getAbilities().flying) return Motion.FALL;
        if (air) return player.getY() > player.yOld ? Motion.JUMP : Motion.FALL;
        if (tick < landEnd) return Motion.LAND;
        return Motion.ground(player.isCrouching() || player.isVisuallyCrawling(), moving, player.isSprinting(),
                !heldItem().isEmpty());
    }

    private PlayState animate(AnimationState<AntPlayer> state) {
        Motion motion = motion();
        var controller = state.getController();
        int swing = motion == Motion.ATTACK ? player.swingTime : -1;
        if ((swing >= 0 && (lastSwing < 0 || swing < lastSwing))
                || (motion == Motion.HURT && player.hurtTime > lastHurt)) controller.forceAnimationReset();
        lastSwing = swing;
        lastHurt = player.hurtTime;
        double speed = switch (motion) {
            case WALK, RUN, SNEAK_WALK, CARRY -> {
                double stride = motion == Motion.RUN ? 0.28 : motion == Motion.SNEAK_WALK ? 0.065 : 0.17;
                yield Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld) / stride, 0.5, 2.5);
            }
            case ATTACK -> Mth.clamp(11.2 / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
            case CLIMB -> climbSpeed(state, motion.clip);
            case DEATH -> 1.25;
            default -> 1;
        };
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(motion.clip);
    }
}
