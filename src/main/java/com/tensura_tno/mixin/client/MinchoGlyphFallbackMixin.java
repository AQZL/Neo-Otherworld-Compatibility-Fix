package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.tensura_tno.client.localization.GreatSageMinchoGlyphFallback;
import com.tensura_tno.client.localization.GreatSageSupplementalGlyphs;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(FontSet.class)
public abstract class MinchoGlyphFallbackMixin {
    @Shadow @Final private ResourceLocation name;
    @Shadow private List<GlyphProvider> activeProviders;

    @WrapOperation(method = {"computeGlyphInfo(I)Lnet/minecraft/client/gui/font/FontSet$GlyphInfoFilter;",
            "computeBakedGlyph(I)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"},
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/font/GlyphProvider;getGlyph(I)Lcom/mojang/blaze3d/font/GlyphInfo;"), require = 2)
    private GlyphInfo tensuraTno$resolveMissingMinchoGlyph(
            GlyphProvider provider, int character, Operation<GlyphInfo> original) {
        GlyphInfo glyph = original.call(provider, character);
        if (glyph != null || !"greatsage".equals(name.getNamespace()) || !"mincho".equals(name.getPath())
                || !(provider instanceof TrueTypeGlyphProvider)) return glyph;

        for (GlyphProvider candidate : activeProviders) {
            if (candidate instanceof TrueTypeGlyphProvider) {
                return GreatSageMinchoGlyphFallback.resolve(character, glyph, candidate == provider,
                        provider::getGlyph, GreatSageSupplementalGlyphs::lookup);
            }
        }
        return glyph;
    }
}
