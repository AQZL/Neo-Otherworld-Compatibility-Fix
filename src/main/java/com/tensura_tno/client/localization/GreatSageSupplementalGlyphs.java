package com.tensura_tno.client.localization;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.tensura_tno.mixin.client.SceneFontProvidersAccessor;
import com.tensura_tno.mixin.client.SceneFontSetLookupAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.SpecialGlyphs;
import net.minecraft.resources.ResourceLocation;

public final class GreatSageSupplementalGlyphs {
    public static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath("tensura_tno", "greatsage_cjk");

    private GreatSageSupplementalGlyphs() { }

    public static GlyphInfo lookup(int character) {
        Font font = Minecraft.getInstance().font;
        if (!(font instanceof SceneFontSetLookupAccessor lookup)) return null;
        FontSet fallback = lookup.tensuraTno$getSceneFontSet(FONT);

        if (fallback == null || !FONT.equals(fallback.name())
                || !(fallback instanceof SceneFontProvidersAccessor providers)) return null;
        return fromProviders(character, providers.tensuraTno$sceneGlyphProviders());
    }

    public static GlyphInfo fromProviders(int character, Iterable<? extends GlyphProvider> providers) {
        for (GlyphProvider provider : providers) {
            GlyphInfo glyph = provider.getGlyph(character);
            if (glyph != null && (!(glyph instanceof SpecialGlyphs) || glyph != SpecialGlyphs.MISSING)) return glyph;
        }
        return null;
    }
}
