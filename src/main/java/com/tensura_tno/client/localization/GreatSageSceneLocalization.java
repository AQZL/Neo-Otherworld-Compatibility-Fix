package com.tensura_tno.client.localization;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GreatSageSceneLocalization {
    private static final String ROOT = "/assets/tensura_tno/";
    private static final String SCENE_ROOT = "compat/greatsage/scene/";
    private static final Map<String, String> SCENE = load(SCENE_ROOT + "scene_index.json");
    private static final Map<String, String> BEAT = load(SCENE_ROOT + "beat_index.json");
    private static final Map<String, String> DECORATION = load(SCENE_ROOT + "decoration_index.json");
    private static final Map<String, String> GLYPH = load(SCENE_ROOT + "glyph_index.json");

    private GreatSageSceneLocalization() { }

    public static String scene(String original) {
        return translate(original, SCENE);
    }

    public static String beat(String original) {
        if (original == null) return null;
        return BEAT.containsKey(original) ? translate(original, BEAT) : scene(original);
    }

    public static String decoration(String original) {
        if (original == null) return null;
        return DECORATION.containsKey(original) ? translate(original, DECORATION) : scene(original);
    }

    public static String glyph(String original) {
        return translate(original, GLYPH);
    }

    private static String translate(String original, Map<String, String> index) {
        if (original == null || original.isEmpty()) return original;
        String key = index.get(original);

        return key == null ? original : Component.translatableWithFallback(key, original).getString();
    }

    private static Map<String, String> load(String path) {
        try (var stream = GreatSageSceneLocalization.class.getResourceAsStream(ROOT + path)) {
            if (stream == null) throw new IllegalStateException("Missing Great Sage localization: " + path);
            var object = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, String> result = new LinkedHashMap<>();
            object.entrySet().forEach(entry -> result.put(entry.getKey(), entry.getValue().getAsString()));
            return Map.copyOf(result);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read Great Sage localization: " + path, e);
        }
    }
}
