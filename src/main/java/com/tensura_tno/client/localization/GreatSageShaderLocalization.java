package com.tensura_tno.client.localization;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class GreatSageShaderLocalization {
    private static final String NAMESPACE = "tensura_tno";
    private static final String RESOURCE_ROOT = "compat/greatsage/shader/";
    private static final ResourceLocation RAPHAEL_SOURCE = ResourceLocation.fromNamespaceAndPath(
            "greatsage", "shaders/core/raphael_scene.fsh");
    private static final ResourceLocation RAPHAEL_PATCHES = ResourceLocation.fromNamespaceAndPath(
            NAMESPACE, RESOURCE_ROOT + "raphael_core_patches.json");
    private static final Map<Group, ResourceLocation> LOADED_ATLASES = new ConcurrentHashMap<>();

    private GreatSageShaderLocalization() {}

    public static ResourceProvider providerForReload(ResourceProvider original, Group group) {
        return providerForReload(original, Minecraft.getInstance().options.languageCode, group);
    }

    public static ResourceProvider providerForReload(ResourceProvider original, String locale, Group group) {
        if (locale != null && locale.matches("[a-z0-9_]+")) {
            ResourceLocation includeLocation = group.localizedInclude(locale);
            ResourceLocation atlasLocation = group.localizedAtlas(locale);
            Optional<Resource> include = original.getResource(includeLocation);
            if (include.isPresent() && original.getResource(atlasLocation).isPresent()) {
                Resource localizedInclude = include.get();
                Optional<Resource> core = group == Group.RAPHAEL ? patchedRaphael(original) : Optional.empty();
                if (group != Group.RAPHAEL || core.isPresent()) {
                    LOADED_ATLASES.put(group, atlasLocation);
                    return location -> {
                        if (location.equals(group.originalInclude)) return Optional.of(localizedInclude);
                        if (group == Group.RAPHAEL && location.equals(RAPHAEL_SOURCE)) return core;
                        return original.getResource(location);
                    };
                }
            }
        }
        LOADED_ATLASES.put(group, group.originalAtlas);
        return original;
    }

    private static Optional<Resource> patchedRaphael(ResourceProvider original) {
        Optional<Resource> source = original.getResource(RAPHAEL_SOURCE);
        Optional<Resource> rules = original.getResource(RAPHAEL_PATCHES);
        if (source.isEmpty() || rules.isEmpty()) return Optional.empty();

        try (InputStream shaderStream = source.get().open();
             InputStreamReader ruleReader = new InputStreamReader(rules.get().open(), StandardCharsets.UTF_8)) {
            String shader = new String(shaderStream.readAllBytes(), StandardCharsets.UTF_8);
            JsonArray patches = JsonParser.parseReader(ruleReader).getAsJsonArray();
            if (patches.isEmpty()) return Optional.empty();
            for (JsonElement element : patches) {
                JsonObject patch = element.getAsJsonObject();
                String before = patch.get("before").getAsString();
                String after = patch.get("after").getAsString();
                int count = patch.get("count").getAsInt();
                if (before.isEmpty() || count <= 0 || occurrences(shader, before) != count) {
                    return Optional.empty();
                }
                shader = shader.replace(before, after);
            }
            byte[] bytes = shader.getBytes(StandardCharsets.UTF_8);
            return Optional.of(new Resource(source.get().source(), () -> new ByteArrayInputStream(bytes)));
        } catch (IOException | RuntimeException ignored) {
            return Optional.empty();
        }
    }

    private static int occurrences(String text, String token) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(token, from)) >= 0) {
            count++;
            from += token.length();
        }
        return count;
    }

    public static ResourceLocation loadedAtlas(ResourceLocation original) {
        for (Group group : Group.values()) {
            if (group.originalAtlas.equals(original)) {
                return LOADED_ATLASES.getOrDefault(group, original);
            }
        }
        return original;
    }

    public enum Group {
        CEREMONY("ceremony", "ceremony_glyphs.glsl"),
        RAPHAEL("raphael", "raphael_glyphs.glsl"),
        MENU("menu", "sage_menu_glyphs.glsl");

        private final ResourceLocation originalInclude;
        private final ResourceLocation originalAtlas;
        private final ResourceLocation localizedInclude;
        private final ResourceLocation localizedAtlas;

        Group(String folder, String include) {
            originalInclude = ResourceLocation.fromNamespaceAndPath("greatsage", "shaders/include/" + include);
            originalAtlas = ResourceLocation.fromNamespaceAndPath("greatsage", "textures/" + folder + "/glyphs.png");
            localizedInclude = ResourceLocation.fromNamespaceAndPath(NAMESPACE,
                    RESOURCE_ROOT + "locale/zh_cn/shaders/include/" + include);
            localizedAtlas = ResourceLocation.fromNamespaceAndPath(NAMESPACE,
                    RESOURCE_ROOT + "locale/zh_cn/textures/" + folder + "/glyphs.png");
        }

        ResourceLocation originalInclude() {
            return originalInclude;
        }

        ResourceLocation originalAtlas() {
            return originalAtlas;
        }

        ResourceLocation localizedInclude() {
            return localizedInclude;
        }

        ResourceLocation localizedInclude(String locale) {
            return localizedInclude.withPath(path -> path.replace("locale/zh_cn/", "locale/" + locale + "/"));
        }

        ResourceLocation localizedAtlas() {
            return localizedAtlas;
        }

        ResourceLocation localizedAtlas(String locale) {
            return localizedAtlas.withPath(path -> path.replace("locale/zh_cn/", "locale/" + locale + "/"));
        }
    }
}
