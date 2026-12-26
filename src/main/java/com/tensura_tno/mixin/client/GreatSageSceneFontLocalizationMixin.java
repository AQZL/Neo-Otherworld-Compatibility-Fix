package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import com.tensura_tno.client.localization.GreatSageSceneText;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.SceneFont", remap = false)
public abstract class GreatSageSceneFontLocalizationMixin {
    @ModifyVariable(method = {"trackedWidth", "drawTracked", "column", "latinColumn", "drawPlain"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static String tensura_tno$localizeBeforeSplitting(String original) {
        return GreatSageSceneLocalization.scene(original);
    }

    @Inject(method = "drawPlain(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/String;FFFIF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$cjkPlain(GuiGraphics graphics, String text, float cx, float cy,
                                           float scale, int rgb, float alpha, CallbackInfo ci) {
        String localized = GreatSageSceneLocalization.scene(text);
        if (GreatSageSceneText.usesMincho(localized)) {
            GreatSageSceneText.draw(graphics, localized, cx, cy, scale, rgb, alpha, 0, Float.POSITIVE_INFINITY);
            ci.cancel();
        }
    }

    @Inject(method = "latinColumn(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/String;FFFFIF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$cjkColumn(GuiGraphics graphics, String text, float cx, float top,
                                            float scale, float leading, int rgb, float alpha, CallbackInfo ci) {
        String localized = GreatSageSceneLocalization.scene(text);
        if (GreatSageSceneText.usesMincho(localized)) {
            GreatSageSceneText.column(graphics, localized, cx, top, scale, leading, rgb, alpha);
            ci.cancel();
        }
    }
}
