package com.tensura_tno.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class GreatSageServerSupport {
    private static final ResourceLocation RULES = ResourceLocation.fromNamespaceAndPath(
            "greatsage", "gamerule");
    private static final ResourceLocation THOUGHT = ResourceLocation.fromNamespaceAndPath(
            "greatsage", "thought");

    private GreatSageServerSupport() { }

    public static boolean available() {
        var connection = Minecraft.getInstance().getConnection();

        return supportsServer(connection == null ? null : connection::hasChannel);
    }

    public static boolean supportsServer(@Nullable Predicate<ResourceLocation> hasChannel) {
        return hasChannel != null && hasChannel.test(RULES) && hasChannel.test(THOUGHT);
    }

    private static boolean blocked(CustomPacketPayload payload,
                                   @Nullable Predicate<ResourceLocation> hasChannel) {
        ResourceLocation id = payload.type().id();
        return "greatsage".equals(id.getNamespace())
                && (hasChannel == null || !hasChannel.test(id));
    }

    public static boolean forwardSupportedWhenNeeded(
            CustomPacketPayload first, CustomPacketPayload[] rest,
            @Nullable Predicate<ResourceLocation> hasChannel, Consumer<CustomPacketPayload> send) {
        boolean needsFiltering = blocked(first, hasChannel);
        for (CustomPacketPayload payload : rest) {
            needsFiltering |= blocked(payload, hasChannel);
        }
        if (!needsFiltering) return false;

        if (!blocked(first, hasChannel)) send.accept(first);
        for (CustomPacketPayload payload : rest) {
            if (!blocked(payload, hasChannel)) send.accept(payload);
        }
        return true;
    }
}
