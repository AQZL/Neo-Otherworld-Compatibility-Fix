package com.tensura_tno.network;

import com.tensura_tno.client.compat.GreatSageBlockedSkills;
import com.tensura_tno.compat.greatsage.GreatSageCompat;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

public final class GreatSageBlacklistPackets {
    private GreatSageBlacklistPackets() { }

    public record SyncPayload(List<String> ids) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath("tensura_tno", "greatsage_blocked_skills"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(32768)), SyncPayload::ids, SyncPayload::new);

        public SyncPayload { ids = List.copyOf(ids); }

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerS2C() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncPayload.TYPE, SyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (GreatSageCompat.enabled()) GreatSageBlockedSkills.replace(Set.copyOf(payload.ids()));
                }));
    }

    public static void send(ServerPlayer player, Set<String> ids) {
        if (!GreatSageCompat.enabled()) return;
        NetworkManager.sendToPlayer(player, new SyncPayload(List.copyOf(ids)));
    }
}
