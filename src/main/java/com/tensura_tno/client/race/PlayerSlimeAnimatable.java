package com.tensura_tno.client.race;

import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

public final class PlayerSlimeAnimatable extends RacePlayerAnimatable {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.slime.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.slime.walk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.slime.swim");
    private static final RawAnimation DAMAGE = RawAnimation.begin().thenPlayAndHold("animation.slime.damage");
    private static final RawAnimation JUMP = RawAnimation.begin().thenPlayAndHold("animation.slime.jump");
    private static final RawAnimation LAND = RawAnimation.begin().thenPlayAndHold("animation.slime.land");
    private int lastTick = -1;
    private int landingUntil;
    private boolean wasAirborne;

    public PlayerSlimeAnimatable(Player player) { super(player); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 1, this::motion));
    }

    private PlayState motion(AnimationState<PlayerSlimeAnimatable> state) {
        boolean air = airborne(player);
        int tick = player.tickCount;
        if (tick != lastTick) {
            if (wasAirborne && player.onGround() && tick - lastTick <= 2) landingUntil = tick + 10;
            wasAirborne = air;
            lastTick = tick;
        }
        RawAnimation clip;
        if (player.isSleeping() || player.isDeadOrDying() || shouldSit(player)) clip = IDLE;
        else if (player.hurtTime > 0) clip = DAMAGE;
        else if (player.isInWaterOrBubble() || player.isSwimming()) clip = SWIM;
        else if (air) clip = JUMP;
        else if (player.onGround() && tick < landingUntil) clip = LAND;
        else if (player.isFallFlying() || player.isAutoSpinAttack()) clip = SWIM;
        else clip = moving(player) ? WALK : IDLE;

        double speed = clip == JUMP || clip == LAND ? 2
                : clip == WALK && player.isSprinting() ? 1.5 : 1;
        state.getController().setAnimationSpeed(speed);
        return state.setAndContinue(clip);
    }
}
