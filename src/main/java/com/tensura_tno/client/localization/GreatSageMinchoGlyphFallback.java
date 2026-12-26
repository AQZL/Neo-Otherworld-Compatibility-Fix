package com.tensura_tno.client.localization;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.font.GlyphInfo;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

public final class GreatSageMinchoGlyphFallback {
    private static final Map<Integer, int[]> CANDIDATES = load();

    private GreatSageMinchoGlyphFallback() { }

    public static GlyphInfo resolve(int character, GlyphInfo original, boolean eligible,
                                    IntFunction<GlyphInfo> primaryLookup) {
        return resolve(character, original, eligible, primaryLookup, ignored -> null);
    }

    public static GlyphInfo resolve(int character, GlyphInfo original, boolean eligible,
                                    IntFunction<GlyphInfo> primaryLookup, IntFunction<GlyphInfo> supplementalLookup) {
        if (original != null || !eligible) return original;
        GlyphInfo supplemental = supplementalLookup.apply(character);
        if (supplemental != null) return supplemental;
        int[] candidates = CANDIDATES.get(character);
        if (candidates != null) {
            for (int candidate : candidates) {
                GlyphInfo replacement = primaryLookup.apply(candidate);
                if (replacement != null) return replacement;
            }
        }
        return null;
    }

    private static Map<Integer, int[]> load() {
        String path = "/assets/tensura_tno/compat/greatsage/scene/mincho_glyph_fallbacks.json";
        try (var stream = GreatSageMinchoGlyphFallback.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing glyph aliases: " + path);
            var object = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<Integer, int[]> aliases = new LinkedHashMap<>();
            object.entrySet().forEach(entry -> {
                String source = entry.getKey();
                String alternatives = entry.getValue().getAsString();
                if (source.codePointCount(0, source.length()) != 1 || alternatives.isEmpty()) {
                    throw new IllegalStateException("Invalid mincho glyph alias: " + source);
                }
                aliases.put(source.codePointAt(0), alternatives.codePoints().toArray());
            });
            return Map.copyOf(aliases);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read glyph aliases: " + path, exception);
        }
    }
}
