package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageUiLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.WhatsNewScreen", remap = false)
public class GreatSageWhatsNewLocalizationMixin {
    @ModifyConstant(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            constant = @Constant(stringValue = "新情報"), remap = false, require = 0)
    private String tensura_tno$localizeNewsHeading(String original) {
        return GreatSageUiLocalization.localize(original);
    }
}
