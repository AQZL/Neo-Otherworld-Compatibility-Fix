package com.tensura_tno.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.nododiiiii.ponderer.neoforge.sticksnapshot.client.NeoForgeShowInterfaceClient", remap = false)
public abstract class PondererShowInterfaceGuardMixin {
    @Inject(method = "showInterfaceStep(Lcom/nododiiiii/ponderer/ponder/DslScene$DslStep;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void tensuraTno$skipDisabledInterfacePreview(CallbackInfo ci) {
        ci.cancel();
    }
}
