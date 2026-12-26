package com.tensura_tno.client.race;

import com.tensura_tno.race.InsectForm;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Map;

public final class AntAccessoryLayer extends InsectAccessoryLayer<AntAccessoryLayer.Accessories> {
    private static final Parts PARTS = new Parts("ant_player", InsectForm.ANT_INSECTAR);
    static final String IDLE = "animation.ant_player.accessory_idle";
    private static final Map<Player, Accessories> PLAYERS = new IdentityHashMap<>();

    public AntAccessoryLayer(PlayerRenderer parent) { super(parent, PARTS); }

    static void forget(Player player) { PLAYERS.remove(player); }
    public static boolean appliesTo(AbstractClientPlayer player) { return PARTS.appliesTo(player); }

    @Override Accessories forPlayer(AbstractClientPlayer player) {
        return appliesTo(player) ? PLAYERS.computeIfAbsent(player, Accessories::new) : null;
    }

    static final class Accessories extends RacePlayerAnimatable {
        private static final RawAnimation LOOP = RawAnimation.begin().thenLoop(IDLE);
        Accessories(Player player) { super(player); }

        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "accessories", 0, state -> state.setAndContinue(LOOP)));
        }
    }
}
