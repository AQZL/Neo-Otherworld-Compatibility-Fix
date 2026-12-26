package com.tensura_tno.client.race;

import com.tensura_tno.race.InsectForm;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Map;

public final class BeeAccessoryLayer extends InsectAccessoryLayer<InsectAccessoryLayer.WingedAccessories> {
    private static final Parts PARTS = new Parts("bee_player", InsectForm.BEE_INSECTAR);
    private static final Map<Player, WingedAccessories> PLAYERS = new IdentityHashMap<>();
    static final String IDLE = "animation.bee_player.accessory_idle";
    static final String FLY = "animation.bee_player.accessory_fly";

    private static final RawAnimation REST = RawAnimation.begin().thenLoop(IDLE);
    private static final RawAnimation BEAT = RawAnimation.begin().thenLoop(FLY);

    public BeeAccessoryLayer(PlayerRenderer parent) { super(parent, PARTS); }

    static void forget(Player player) { PLAYERS.remove(player); }
    public static boolean appliesTo(AbstractClientPlayer player) { return PARTS.appliesTo(player); }

    public static boolean replacesElytra(AbstractClientPlayer player) {
        return PARTS.replacesElytra(player, "forewing");
    }

    @Override WingedAccessories forPlayer(AbstractClientPlayer player) {
        return appliesTo(player) ? PLAYERS.computeIfAbsent(player,
                p -> new WingedAccessories(p, InsectFlight.bee(), REST, BEAT)) : null;
    }

    @Override RenderType renderType(ResourceLocation texture, boolean ghost) {
        return RenderType.entityTranslucentCull(texture);
    }
}
