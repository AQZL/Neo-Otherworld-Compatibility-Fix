package com.tensura_tno.client.race;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

final class FairyPlayer extends RacePlayerAnimatable {
    private static final Map<Player, FairyPlayer> PLAYERS = new IdentityHashMap<>();
    private final Flight flight = new Flight();

    private FairyPlayer(Player player) { super(player); }
    static FairyPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, FairyPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, HOVER, FLY, GLIDE, SNEAK;

        final RawAnimation clip = RawAnimation.begin().thenLoop("animation.fairy_player." + name().toLowerCase(Locale.ROOT));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wings_and_jewelry", 2,
                state -> state.setAndContinue(motion().clip)));
    }

    private Motion motion() {
        boolean resting = player.isPassenger() || player.isSleeping() || player.isDeadOrDying()
                || player.isVisuallySwimming() || player.isAutoSpinAttack() || player.onClimbable()
                || player.isInWaterOrBubble() || player.isInLava();
        boolean powered = player.getAbilities().flying;
        boolean air = !resting && (!player.onGround() || powered);
        boolean moving = moving(player);
        Motion flying = flight.select(player.tickCount, air, player.isFallFlying(), powered,
                player != Minecraft.getInstance().player, moving, player.getY() - player.yOld);
        if (flying != null) return flying;
        if (resting || air) return Motion.IDLE;
        if (player.isCrouching()) return Motion.SNEAK;
        if (!moving) return Motion.IDLE;
        return player.isSprinting() ? Motion.RUN : Motion.WALK;
    }

    static final class Flight {
        private int lastTick = -1, levelTicks;

        Motion select(int tick, boolean air, boolean gliding, boolean powered, boolean remote,
                      boolean moving, double dy) {
            if (tick != lastTick) {
                if (tick < lastTick || tick - lastTick > 3) levelTicks = 0;
                levelTicks = air && remote && !gliding && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
                lastTick = tick;
            }
            if (!air) return null;
            if (gliding) return Motion.GLIDE;
            if (!powered && levelTicks < 5) return null;
            return moving || Math.abs(dy) > 0.04 ? Motion.FLY : Motion.HOVER;
        }
    }
}
