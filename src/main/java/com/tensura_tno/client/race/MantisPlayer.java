package com.tensura_tno.client.race;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Map;

final class MantisPlayer extends WingedInsectPlayer {
    private static final Map<Player, MantisPlayer> PLAYERS = new IdentityHashMap<>();
    static final Map<Motion, RawAnimation> CLIPS = clips(InsectPreview.MANTIS, Motion.ATTACK, Motion.CAPTURE, Motion.SLASH);

    private MantisPlayer(Player player) { super(player, InsectPreview.MANTIS, CLIPS); }
    static MantisPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, MantisPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    @Override Motion strike() {
        var hand = player.swingingArm == null ? InteractionHand.MAIN_HAND : player.swingingArm;
        return strike(player.isCrouching(), player.getItemInHand(hand).isEmpty());
    }

    static Motion strike(boolean crouching, boolean empty) {
        if (!empty) return Motion.SLASH;
        return crouching ? Motion.CAPTURE : Motion.ATTACK;
    }
}
