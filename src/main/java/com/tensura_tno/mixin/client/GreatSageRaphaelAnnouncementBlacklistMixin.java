package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import dev.dedek.greatsage.network.RaphaelEvolutionPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.RaphaelEvolutionService", remap = false)
public abstract class GreatSageRaphaelAnnouncementBlacklistMixin {
    @WrapOperation(method = "begin(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/PacketDistributor;sendToPlayer(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;[Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"),
            remap = false, require = 0)
    private static void tensuraTno$skipDisabledRaphaelScene(ServerPlayer player, CustomPacketPayload payload,
                                                          CustomPacketPayload[] extra, Operation<Void> original) {
        if (payload instanceof RaphaelEvolutionPayload evolution && !evolution.complete()
                && GreatSageSkillBlacklist.disabled(ResourceLocation.fromNamespaceAndPath("greatsage", "raphael"))) {
            return;
        }
        original.call(player, payload, extra);
    }
}
