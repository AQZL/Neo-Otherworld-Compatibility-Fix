package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import com.tensura_tno.client.localization.GreatSageBirthBeatText;
import com.tensura_tno.client.localization.GreatSageSceneLayout;
import net.minecraft.client.gui.GuiGraphics;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.Ep1Birth", remap = false)
public abstract class GreatSageBirthDecorationLocalizationMixin {
    @ModifyConstant(method = "spaced", constant = @Constant(floatValue = 0.4F), require = 0)
    private float tensura_tno$centerSpacedWord(float original, GuiGraphics graphics, int width, int height, float time, String text) {
        return GreatSageSceneLayout.spacedStart(text.length());
    }

    @ModifyConstant(method = "spaced", constant = @Constant(floatValue = 0.2F), require = 0)
    private float tensura_tno$fitSpacedWord(float original, GuiGraphics graphics, int width, int height, float time, String text) {
        return GreatSageSceneLayout.spacedStep(text.length());
    }

    @WrapOperation(method = "diamond", at = @At(value = "INVOKE",
            target = "Ldev/dedek/greatsage/client/SceneFont;column(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/String;FFFFIF)V"), require = 0)
    private void tensura_tno$fitTranslatedColumn(GuiGraphics graphics, String text, float x, float top,
                                               float scale, float leading, int color, float alpha, Operation<Void> original) {
        var fitted = GreatSageSceneLayout.fitColumn(text.length(), top, scale, leading, graphics.guiHeight());
        original.call(graphics, text, x, fitted.top(), fitted.scale(), fitted.leading(), color, alpha);
    }

    @WrapOperation(method = "diamond", at = @At(value = "INVOKE",
            target = "Ldev/dedek/greatsage/client/Ep1Birth$Beat;a()Ljava/lang/String;",
            ordinal = 0), require = 0)
    private String tensura_tno$preserveRevealVariant(@Coerce Object beat, Operation<String> original) {
        return beat instanceof GreatSageBirthBeatText text ? text.tensura_tno$originalTitle() : original.call(beat);
    }

    @ModifyConstant(method = "failure", constant = {
            @Constant(stringValue = "Failure Failure Failure Failure Failure Failure "),
            @Constant(stringValue = "Failure ")}, require = 0)
    private String tensura_tno$localizeFailureAndWidth(String original) {
        return GreatSageSceneLocalization.decoration(original);
    }

    @ModifyConstant(method = "attached", constant = @Constant(stringValue = "Attached"), require = 0)
    private String tensura_tno$localizeAttached(String original) {
        return GreatSageSceneLocalization.decoration(original);
    }

    @ModifyConstant(method = "diamond", constant = {
            @Constant(stringValue = "成"), @Constant(stringValue = "功"),
            @Constant(stringValue = "獲"), @Constant(stringValue = "得")}, require = 0)
    private String tensura_tno$localizeFlankingWords(String original) {
        return GreatSageSceneLocalization.decoration(original);
    }
}
