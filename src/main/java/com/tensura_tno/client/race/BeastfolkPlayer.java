package com.tensura_tno.client.race;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

final class BeastfolkPlayer extends RacePlayerAnimatable {
    private static final Map<Player, BeastfolkPlayer> PLAYERS = new IdentityHashMap<>();

    private BeastfolkPlayer(Player player) { super(player); }
    static BeastfolkPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, BeastfolkPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    enum Motion {
        IDLE, WALK, RUN, JUMP, SNEAK, SWIM;

        final RawAnimation clip = RawAnimation.begin().thenLoop("animation.beastfolk." + name().toLowerCase(Locale.ROOT));

        static Motion select(boolean swimming, boolean airborne, boolean crouching, boolean moving, boolean sprinting) {
            if (swimming) return SWIM;
            if (airborne) return JUMP;
            if (crouching) return SNEAK;
            if (!moving) return IDLE;
            return sprinting ? RUN : WALK;
        }
    }

    private Motion motion() {
        if (player.isPassenger() || player.isSleeping() || player.isDeadOrDying() || player.isFallFlying()
                || player.isAutoSpinAttack() || player.getAbilities().flying || player.onClimbable()) return Motion.IDLE;
        boolean swimming = player.isInWaterOrBubble() && player.isVisuallySwimming();
        return Motion.select(swimming, airborne(player), player.isCrouching() || player.isVisuallyCrawling(),
                moving(player), player.isSprinting());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "ears_and_tail", 2,
                state -> state.setAndContinue(motion().clip)));
    }
}
