package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeGlyphProviderConcurrencyMixin {
    @WrapMethod(method = "getGlyph(I)Lcom/mojang/blaze3d/font/GlyphInfo;", require = 1)
    private GlyphInfo tensuraTno$serializeGlyph(int character, Operation<GlyphInfo> original) {
        synchronized (this) {
            return original.call(character);
        }
    }

    @WrapMethod(method = "getSupportedGlyphs()Lit/unimi/dsi/fastutil/ints/IntSet;", require = 1)
    private IntSet tensuraTno$serializeSupportedGlyphs(Operation<IntSet> original) {
        synchronized (this) {
            return original.call();
        }
    }

    @WrapMethod(method = "close()V", require = 1)
    private void tensuraTno$serializeClose(Operation<Void> original) {
        synchronized (this) {
            original.call();
        }
    }
}
