package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tensura_tno.client.localization.BarriersClientLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "com.tensurabarriers.client.BarrierEditorScreen",
        "com.tensurabarriers.client.PresetBankScreen",
        "com.tensurabarriers.client.PresetImportScreen",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen"
}, remap = false)
public class BarriersScreenNamesLocalizationMixin {
    @ModifyReturnValue(method = "pretty(Ljava/lang/String;)Ljava/lang/String;",
            at = @At("RETURN"), remap = false, require = 0)
    private static String tensura_tno$localizeDisplayName(String original) {
        return BarriersClientLocalization.localize(original);
    }
}
