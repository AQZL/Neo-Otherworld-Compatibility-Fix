package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.BarriersClientLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Pseudo
@Mixin(targets = "com.tensurabarriers.client.PresetBankScreen", remap = false)
public abstract class BarriersPresetBankLocalizationMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I", remap = true),
            slice = @Slice(to = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I",
                    ordinal = 3, shift = At.Shift.BEFORE, remap = true)),
            index = 1, remap = false, require = 0)
    private String tensuraTno$localizeListHeadings(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I", remap = true),
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I",
                    ordinal = 3, shift = At.Shift.AFTER, remap = true)),
            index = 1, remap = false, require = 0)
    private String tensuraTno$localizePresetDetails(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;",
            ordinal = 1, remap = true), index = 0, remap = false, require = 0)
    private String tensuraTno$localizeStorageSource(String text) {
        return BarriersClientLocalization.localize(text);
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;width(Ljava/lang/String;)I",
            remap = true), index = 0, remap = false, require = 0)
    private String tensuraTno$measureLocalizedCount(String text) {
        return BarriersClientLocalization.localize(text);
    }
}
