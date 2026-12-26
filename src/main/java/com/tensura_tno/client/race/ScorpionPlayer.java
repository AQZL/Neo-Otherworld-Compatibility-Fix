package com.tensura_tno.client.race;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.IdentityHashMap;
import java.util.Map;

final class ScorpionPlayer extends MouthItemPlayer {
    private static final Map<Player, ScorpionPlayer> PLAYERS = new IdentityHashMap<>();
    private final InsectLimbAnimation animation;

    private ScorpionPlayer(Player player) {
        super(player);
        animation = new InsectLimbAnimation(player, InsectLimbAnimation.Rig.SCORPION_BODY);
    }

    static ScorpionPlayer get(Player player) { return PLAYERS.computeIfAbsent(player, ScorpionPlayer::new); }
    static void forget(Player player) { PLAYERS.remove(player); }

    @Override ItemStack heldItem() {
        return RaceModelPreview.insect(player) == null ? super.heldItem() : ItemStack.EMPTY;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        animation.register(this, controllers);
    }
}
