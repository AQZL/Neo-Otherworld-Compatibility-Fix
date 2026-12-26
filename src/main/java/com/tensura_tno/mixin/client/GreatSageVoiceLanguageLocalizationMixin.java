package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageUiLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.voice.VoiceLanguage", remap = false)
public class GreatSageVoiceLanguageLocalizationMixin {
    @Inject(method = "label()Ljava/lang/String;", at = @At("RETURN"),
            cancellable = true, remap = false, require = 0)
    private void tensura_tno$localizeLanguageLabel(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(GreatSageUiLocalization.localize(cir.getReturnValue()));
    }
}
