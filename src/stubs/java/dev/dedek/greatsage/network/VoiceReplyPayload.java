package dev.dedek.greatsage.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record VoiceReplyPayload(List<String> clips, String subtitle, List<String> args) implements CustomPacketPayload {
    @Override
    public Type<? extends CustomPacketPayload> type() { throw new AssertionError("stub"); }
}
