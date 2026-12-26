package com.tensura_tno.client.race;

import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Map;

final class BeetlePlayer extends WingedInsectPlayer {
    private static final Map<Player, BeetlePlayer> PLAYERS = new IdentityHashMap<>();
    static final Map<Motion, RawAnimation> CLIPS = clips(InsectPreview.BEETLE, Motion.ATTACK, Motion.PINCER);

    private BeetlePlayer(Player player) { super(player, InsectPreview.BEETLE, CLIPS); }
    static BeetlePlayer get(Player player) { return PLAYERS.computeIfAbsent(player, BeetlePlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    @Override Motion strike() { return heldItem().isEmpty() ? Motion.PINCER : Motion.ATTACK; }
}
