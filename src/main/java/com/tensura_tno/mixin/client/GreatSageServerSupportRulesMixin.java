package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.GreatSageServerSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.GreatSageRules", remap = false)
public abstract class GreatSageServerSupportRulesMixin {
    @Inject(method = {"allows(Lnet/minecraft/client/player/LocalPlayer;)Z",
            "tools()Z", "progression()Z", "reincarnation()Z"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$requireServerSupport(CallbackInfoReturnable<Boolean> cir) {
        if (!GreatSageServerSupport.available()) cir.setReturnValue(false);
    }
}
