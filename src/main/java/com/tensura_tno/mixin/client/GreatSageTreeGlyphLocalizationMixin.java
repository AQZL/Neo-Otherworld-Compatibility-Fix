package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.SkillTreeView", remap = false)
public abstract class GreatSageTreeGlyphLocalizationMixin {
    @ModifyExpressionValue(method = "node", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;getOrDefault(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object tensura_tno$localizeGlyphBeforeLayout(Object original) {
        return original instanceof String text ? GreatSageSceneLocalization.glyph(text) : original;
    }
}
