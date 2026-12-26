package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.WorldVoiceOverlay", remap = false)
public abstract class GreatSageWorldVoiceLocalizationMixin {
    @ModifyVariable(method = {"trackedWidth", "drawTracked"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static String tensura_tno$localizeTitleBeforeLayout(String original) {
        return GreatSageSceneLocalization.scene(original);
    }
}
