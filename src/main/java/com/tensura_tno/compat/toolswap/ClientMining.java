package com.tensura_tno.compat.toolswap;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

public interface ClientMining {
    void tnoToolSwap$apply(SwapResult result);

    static void receive(SwapResult result) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null && minecraft.player != null && minecraft.level != null
                && result.dimension().equals(minecraft.level.dimension().location())) {
            ((ClientMining) minecraft.gameMode).tnoToolSwap$apply(result);
            if (result.toolChanged()) PacketDistributor.sendToServer(new SwapSeen(result.dimension(), result.sequence()));
        }
    }
}
