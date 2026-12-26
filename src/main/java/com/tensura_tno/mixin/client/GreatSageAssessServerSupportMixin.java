package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.GreatSageServerSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.AssessMode", remap = false)
public abstract class GreatSageAssessServerSupportMixin {
    @Inject(method = "open()V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$requireServerSupport(CallbackInfo ci) {
        if (!GreatSageServerSupport.available()) ci.cancel();
    }
}
