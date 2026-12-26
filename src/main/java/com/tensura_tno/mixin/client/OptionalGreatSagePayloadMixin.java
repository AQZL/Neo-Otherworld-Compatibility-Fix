package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.GreatSageServerSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(value = PacketDistributor.class, remap = false)
public abstract class OptionalGreatSagePayloadMixin {
    @Inject(method = "sendToServer(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;[Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
            at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$skipUnavailableGreatSagePayloads(
            CustomPacketPayload first, CustomPacketPayload[] rest, CallbackInfo ci) {
        var connection = Minecraft.getInstance().getConnection();
        if (GreatSageServerSupport.forwardSupportedWhenNeeded(first, rest,
                connection == null ? null : connection::hasChannel,
                payload -> Objects.requireNonNull(connection).send(payload))) {
            ci.cancel();
        }
    }
}
