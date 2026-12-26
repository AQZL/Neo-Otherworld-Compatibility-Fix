package com.tensura_tno.network;

import com.tensura_tno.TensuraTNOMod;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class RimuruModePackets {
    public static final String NBT_PENDING_RIMURU_MODE = "tensura_tno:pending_rimuru_mode";

    public static volatile boolean clientNextMenuFromCharacterReset = false;
    public static volatile boolean clientNextMenuFromCharacterResetForRules = false;

    public static boolean isClientCheckboxEnabled() {
        return com.tensura_tno.TensuraTNOCompatConfig.isRimuruModeCheckboxEnabled();
    }

    private RimuruModePackets() {}

    public record CharacterResetMenuPayload(boolean fromCharacterReset) implements CustomPacketPayload {
        public static final Type<CharacterResetMenuPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "rimuru_char_reset_marker"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CharacterResetMenuPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, CharacterResetMenuPayload::fromCharacterReset,
                        CharacterResetMenuPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetRimuruPendingPayload(boolean checked) implements CustomPacketPayload {
        public static final Type<SetRimuruPendingPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "set_rimuru_pending"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetRimuruPendingPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, SetRimuruPendingPayload::checked,
                        SetRimuruPendingPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerC2S() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S,
                SetRimuruPendingPayload.TYPE, SetRimuruPendingPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> handleSetPending(payload, context)));
    }

    public static void registerS2C() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C,
                CharacterResetMenuPayload.TYPE, CharacterResetMenuPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    clientNextMenuFromCharacterReset = payload.fromCharacterReset();
                    clientNextMenuFromCharacterResetForRules = payload.fromCharacterReset();
                }));
    }

    public static void notifyCharacterReset(ServerPlayer player) {
        try {
            NetworkManager.sendToPlayer(player, new CharacterResetMenuPayload(true));
        } catch (Throwable t) {
            com.tensura_tno.TensuraTNOMod.LOGGER.warn(
                    "[TensuraTNO] Failed to send character-reset marker to {}: {}",
                    player.getGameProfile().getName(), t.toString());
        }
    }

    private static void handleSetPending(SetRimuruPendingPayload payload, NetworkManager.PacketContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return;
        if (!payload.checked()) {
            player.getPersistentData().remove(NBT_PENDING_RIMURU_MODE);
            return;
        }
        if (!(player.containerMenu instanceof ReincarnationMenu menu) || menu.isChangeRaceOnly()) {
            player.getPersistentData().remove(NBT_PENDING_RIMURU_MODE);
            return;
        }

        net.minecraft.server.MinecraftServer srv = player.getServer();
        boolean dedicated = srv != null && srv.isDedicatedServer();
        if (dedicated && !com.tensura_tno.TensuraTNOCompatConfig.isRimuruModeCheckboxEnabled()) {
            player.getPersistentData().remove(NBT_PENDING_RIMURU_MODE);
            return;
        }
        player.getPersistentData().putBoolean(NBT_PENDING_RIMURU_MODE, true);
    }
}
