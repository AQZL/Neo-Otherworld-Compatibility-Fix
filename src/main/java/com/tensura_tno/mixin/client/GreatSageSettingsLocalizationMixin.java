package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageUiLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.SettingsView", remap = false)
public class GreatSageSettingsLocalizationMixin {
    @Inject(method = "shown(Ldev/dedek/greatsage/client/SettingsView$Entry;)Ljava/lang/String;",
            at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void tensura_tno$localizeShownValue(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(GreatSageUiLocalization.localize(cir.getReturnValue()));
    }
}
