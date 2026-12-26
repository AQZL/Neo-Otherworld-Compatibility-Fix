package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageServerAccess;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.AssessService", remap = false)
public abstract class GreatSageAssessServiceSecurityMixin {
    @Inject(method = "assess(Lnet/minecraft/server/level/ServerPlayer;I)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorize(ServerPlayer player, int entityId, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) ci.cancel();
    }
}
