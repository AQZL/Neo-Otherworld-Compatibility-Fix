package dev.dedek.greatsage.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RaphaelEvolutionPayload(boolean complete) implements CustomPacketPayload {
    @Override
    public Type<? extends CustomPacketPayload> type() { throw new AssertionError("stub"); }
}
