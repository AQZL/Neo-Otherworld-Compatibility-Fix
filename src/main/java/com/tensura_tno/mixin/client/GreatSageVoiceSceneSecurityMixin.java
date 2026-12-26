package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSceneProtection;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.VoiceService", remap = false)
public abstract class GreatSageVoiceSceneSecurityMixin {
    @Inject(method = "handle(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Ljava/lang/String;I)V",
            at = @At("HEAD"), remap = false, require = 0)
    private static void tensuraTno$endProtectionBeforeVoiceAction(ServerPlayer player, String command,
                                                                String argument, int target, CallbackInfo ci) {
        GreatSageSceneProtection.resumeActions(player);
    }
}
