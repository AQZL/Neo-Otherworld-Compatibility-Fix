package com.tensura_tno.compat.toolswap;

import com.tensura_tno.TensuraTNOMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SwapSeen(ResourceLocation dimension, int sequence) implements CustomPacketPayload {
    public static final Type<SwapSeen> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "tool_swap_seen"));
    public static final StreamCodec<ByteBuf, SwapSeen> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SwapSeen::dimension, ByteBufCodecs.VAR_INT, SwapSeen::sequence, SwapSeen::new);

    @Override
    public Type<SwapSeen> type() {
        return TYPE;
    }

    public interface Listener {
        void tnoToolSwap$seen(SwapSeen seen);
    }
}
