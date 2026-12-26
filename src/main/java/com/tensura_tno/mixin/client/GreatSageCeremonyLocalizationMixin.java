package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import com.tensura_tno.client.localization.GreatSageSceneText;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.CeremonyScene", remap = false)
public abstract class GreatSageCeremonyLocalizationMixin {
    @ModifyReturnValue(method = "rankKana", at = @At("RETURN"), require = 0)
    private static String tensura_tno$localizeRankBeforeLayout(String original) {
        return GreatSageSceneLocalization.scene(original);
    }

    @ModifyConstant(method = "fusionNames", constant = {
            @Constant(stringValue = "統"), @Constant(stringValue = "合")}, require = 0)
    private static String tensura_tno$localizeFusion(String original) {
        return GreatSageSceneLocalization.decoration(original);
    }

    @Inject(method = "caps(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/String;FFFIFI)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$cjkNames(GuiGraphics graphics, String text, float cx, float cy,
                                           float scale, int rgb, float alpha, int width, CallbackInfo ci) {
        String localized = GreatSageSceneLocalization.scene(text);
        if (GreatSageSceneText.usesMincho(localized)) {
            GreatSageSceneText.draw(graphics, localized, cx, cy, scale, rgb, alpha, 1.6F, width * 0.9F);
            ci.cancel();
        }
    }
}
