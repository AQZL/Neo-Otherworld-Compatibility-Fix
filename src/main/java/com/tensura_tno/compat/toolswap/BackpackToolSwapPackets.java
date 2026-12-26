package com.tensura_tno.compat.toolswap;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BackpackToolSwapPackets {
    private BackpackToolSwapPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(SwapResult.TYPE, SwapResult.CODEC, (result, context) -> ClientMining.receive(result));
        registrar.playToServer(SwapSeen.TYPE, SwapSeen.CODEC, (seen, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ((SwapSeen.Listener) player.gameMode).tnoToolSwap$seen(seen);
            }
        });
    }
}
