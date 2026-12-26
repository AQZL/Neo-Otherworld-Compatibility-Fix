package com.tensura_tno.compat.greatsage;

import com.electronwill.nightconfig.toml.TomlParser;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class GreatSageCompat {
    public static final String CONFIG_FILE = "tensura_tno-common.toml";
    public static final String CONFIG_KEY = "compatibility_patches.greatSagePatches";
    public static final String MINIMUM_VERSION = "0.0.7";
    private static final Logger LOGGER = LoggerFactory.getLogger(GreatSageCompat.class);
    private static final DefaultArtifactVersion MINIMUM = new DefaultArtifactVersion(MINIMUM_VERSION);
    private static final Set<String> SHARED_TARGET_MIXINS = Set.of(
            "MinchoGlyphFallbackMixin",
            "SceneFontSetLookupAccessor",
            "SceneFontProvidersAccessor",
            "TensuraAssessmentDodgeMixin");

    private GreatSageCompat() { }

    public static boolean enabled() {
        return Startup.ENABLED;
    }

    public static boolean isPatchMixin(String mixinClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        return simpleName.contains("GreatSage") || SHARED_TARGET_MIXINS.contains(simpleName);
    }

    static boolean supportsVersion(String version) {
        return version != null && version.matches("[0-9]+(?:\\.[0-9]+)*(?:[-+][0-9A-Za-z._-]+)?")
                && new DefaultArtifactVersion(version).compareTo(MINIMUM) >= 0;
    }

    static boolean readConfiguredEnabled(Path path) throws IOException {
        if (Files.notExists(path)) return true;

        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Object value = new TomlParser().parse(reader).get(CONFIG_KEY);
            if (value == null) return true;
            if (value instanceof Boolean enabled) return enabled;
            throw new IllegalArgumentException(CONFIG_KEY + " must be a boolean");
        }
    }

    private static boolean detect() {
        LoadingModList mods = LoadingModList.get();
        if (mods == null) return false;
        String version = mods.getMods().stream()
                .filter(mod -> "greatsage".equals(mod.getModId()))
                .map(mod -> mod.getVersion().toString())
                .findFirst().orElse(null);
        if (!supportsVersion(version)) {
            if (version != null) LOGGER.info("Skipping TNO Great Sage patches: {} requires {} or newer",
                    version, MINIMUM_VERSION);
            return false;
        }
        try {
            boolean enabled = readConfiguredEnabled(FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE));
            LOGGER.info("TNO Great Sage patches {} for {} (startup setting)",
                    enabled ? "enabled" : "disabled", version);
            return enabled;
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("Cannot read {} from {}; skipping TNO Great Sage patches for this startup",
                    CONFIG_KEY, CONFIG_FILE, failure);
            return false;
        }
    }

    private static final class Startup {
        private static final boolean ENABLED = detect();
    }
}
