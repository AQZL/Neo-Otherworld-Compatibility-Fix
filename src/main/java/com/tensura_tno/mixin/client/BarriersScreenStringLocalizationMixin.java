package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.BarriersClientLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = {
        "com.tensurabarriers.client.BarrierEditorScreen",
        "com.tensurabarriers.client.PresetCodeEntryScreen",
        "com.tensurabarriers.client.PresetImportScreen",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen"
}, remap = false)
public abstract class BarriersScreenStringLocalizationMixin {
    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I",
            remap = true), index = 1, remap = false, require = 0)
    private String tensuraTno$localizeDrawnText(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
            remap = true), index = 1, remap = false, require = 0)
    private String tensuraTno$localizeDrawnTextWithShadow(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;width(Ljava/lang/String;)I",
            remap = true), index = 0, remap = false, require = 0)
    private String tensuraTno$measureLocalizedText(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;",
            remap = true), index = 0, remap = false, require = 0)
    private String tensuraTno$clipLocalizedText(String text) {
        return BarriersClientLocalization.localize(text);
    }
}
