package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.IceAndFireEntityCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "io.github.manasmods.tensura.network.c2s.RequestNamingKeyPacket",
        priority = 500, remap = false)
public abstract class IceAndFireDragonRemainsNamingKeyMixin {
    @Inject(
            method = "canName(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1
    )
    private static void tno$rejectDragonRemainsNamingMenu(Player player, LivingEntity target,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (!IceAndFireEntityCompat.isConfirmedDragonRemains(target)) return;
        if (player != null) {
            player.displayClientMessage(Component.translatable("tensura.naming.cannot_name")
                    .withStyle(ChatFormatting.RED), false);
        }
        cir.setReturnValue(false);
    }
}
