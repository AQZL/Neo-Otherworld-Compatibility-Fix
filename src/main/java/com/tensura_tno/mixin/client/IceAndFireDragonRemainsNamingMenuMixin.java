package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.IceAndFireEntityCompat;
import io.github.manasmods.tensura.network.c2s.RequestNamingMenuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "io.github.manasmods.tensura.network.c2s.RequestNamingMenuPacket",
        priority = 500, remap = false)
public abstract class IceAndFireDragonRemainsNamingMenuMixin {
    @Inject(
            method = "name(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/server/level/ServerPlayer;"
                    + "Lio/github/manasmods/tensura/network/c2s/RequestNamingMenuPacket$NamingType;Ljava/lang/String;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1
    )
    private static void tno$rejectDragonRemainsNaming(LivingEntity target, ServerPlayer owner,
                                                     RequestNamingMenuPacket.NamingType type, String name,
                                                     CallbackInfo ci) {
        if (!IceAndFireEntityCompat.isConfirmedDragonRemains(target)) return;
        if (owner != null) {
            owner.displayClientMessage(Component.translatable("tensura.naming.cannot_name")
                    .withStyle(ChatFormatting.RED), false);
        }
        ci.cancel();
    }
}
