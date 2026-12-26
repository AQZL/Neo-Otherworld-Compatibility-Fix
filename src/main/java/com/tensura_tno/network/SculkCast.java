package com.tensura_tno.network;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.client.race.SculkRenderer;
import com.tensura_tno.race.SculkForm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record SculkCast(int entityId, ResourceLocation skill) implements CustomPacketPayload {
    private static final Type<SculkCast> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "sculk_cast"));
    private static final StreamCodec<ByteBuf, SculkCast> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SculkCast::entityId, ResourceLocation.STREAM_CODEC, SculkCast::skill, SculkCast::new);

    @Override public Type<SculkCast> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(TYPE, CODEC, (cast, context) -> {
            var entity = context.player().level().getEntity(cast.entityId());
            if (entity instanceof Player player) SculkRenderer.cast(player, cast.skill());
        });
    }

    public static void send(ServerPlayer owner, ResourceLocation skill) {
        if (SculkForm.physical(owner) == null) return;
        var packet = new SculkCast(owner.getId(), skill);
        packet.sendTo(owner);
        for (var watcher : owner.serverLevel().getChunkSource().chunkMap.getPlayersWatching(owner)) {
            if (watcher != owner) packet.sendTo(watcher);
        }
    }

    private void sendTo(ServerPlayer observer) {
        if (observer.connection != null && observer.connection.hasChannel(TYPE)) observer.connection.send(this);
    }
}
