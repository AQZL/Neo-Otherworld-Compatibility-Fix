package com.tensura_tno.compat.toolswap;

import com.tensura_tno.TensuraTNOMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SwapResult(ResourceLocation dimension, BlockPos pos, int sequence, int slot,
                         boolean miningStarted, boolean toolChanged) implements CustomPacketPayload {
    public static final Type<SwapResult> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "tool_swap_result"));
    public static final StreamCodec<ByteBuf, SwapResult> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SwapResult::dimension,
            BlockPos.STREAM_CODEC, SwapResult::pos,
            ByteBufCodecs.VAR_INT, SwapResult::sequence,
            ByteBufCodecs.VAR_INT, SwapResult::slot,
            ByteBufCodecs.BOOL, SwapResult::miningStarted,
            ByteBufCodecs.BOOL, SwapResult::toolChanged, SwapResult::new);

    @Override
    public Type<SwapResult> type() {
        return TYPE;
    }
}
