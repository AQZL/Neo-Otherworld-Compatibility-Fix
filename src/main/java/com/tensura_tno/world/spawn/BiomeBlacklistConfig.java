package com.tensura_tno.world.spawn;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class BiomeBlacklistConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String LOG_PREFIX = "[TensuraTNO][BiomeBlacklistConfig]";

    public static final boolean DEFAULT_ENABLED = true;

    public static final List<String> DEFAULT_BLACKLIST = List.of(
        "tensura:ancient_forest",
        "tensura:desert_of_death"
    );

    public static final int DEFAULT_SEARCH_RADIUS = 1024;

    public static final int MIN_SEARCH_RADIUS = 64;

    public static final int MAX_SEARCH_RADIUS = 8192;

    public static final int DEFAULT_SEARCH_STEP = 64;

    public static final int MIN_SEARCH_STEP = 16;

    public static final int MAX_SEARCH_STEP = 512;

    public static final ModConfigSpec COMMON_SPEC;

    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    private static final ModConfigSpec.IntValue SEARCH_RADIUS;
    private static final ModConfigSpec.IntValue SEARCH_STEP;

    private static volatile Set<ResourceLocation> cachedBlacklist = Set.of();

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("spawn");

        ENABLED = builder
            .comment("Master toggle for the spawn-biome-blacklist feature.\n" +
                     "When false, the world initial spawn point and player first-login spawn are\n" +
                     "left untouched regardless of the configured blacklist.")
            .define("spawnBiomeBlacklistEnabled", DEFAULT_ENABLED);

        BLACKLIST = builder
            .comment("Biomes that must NOT host the world's initial spawn point or a new player's\n" +
                     "first-login spawn position. Each entry is a ResourceLocation in 'namespace:path'\n" +
                     "form. Invalid entries are logged at WARN and skipped at runtime.\n" +
                     "Default targets the Tensura overworld biomes that apply heavy magicule\n" +
                     "poisoning to unprotected new players.")
            .defineListAllowEmpty(
                "spawnBiomeBlacklist",
                DEFAULT_BLACKLIST,
                () -> "tensura:ancient_forest",
                BiomeBlacklistConfig::isStringEntry
            );

        SEARCH_RADIUS = builder
            .comment("Maximum horizontal radius (in blocks) that the safe-spawn finder will scan\n" +
                     "outward from the original spawn point when relocating.\n" +
                     "Range: [" + MIN_SEARCH_RADIUS + ", " + MAX_SEARCH_RADIUS + "].")
            .defineInRange("spawnSafeSearchRadius", DEFAULT_SEARCH_RADIUS,
                MIN_SEARCH_RADIUS, MAX_SEARCH_RADIUS);

        SEARCH_STEP = builder
            .comment("Sampling step (in blocks) used by the safe-spawn finder while spiral-scanning.\n" +
                     "Smaller values produce a denser grid (more accurate but slower); larger values\n" +
                     "produce a coarser grid.\n" +
                     "Range: [" + MIN_SEARCH_STEP + ", " + MAX_SEARCH_STEP + "].")
            .defineInRange("spawnSafeSearchStep", DEFAULT_SEARCH_STEP,
                MIN_SEARCH_STEP, MAX_SEARCH_STEP);

        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private BiomeBlacklistConfig() {
    }

    public static boolean isEnabled() {
        try {
            return ENABLED.get();
        } catch (IllegalStateException ignored) {
            return DEFAULT_ENABLED;
        }
    }

    public static Set<ResourceLocation> getBlacklist() {
        return cachedBlacklist;
    }

    public static int getSearchRadius() {
        try {
            return SEARCH_RADIUS.get();
        } catch (IllegalStateException ignored) {
            return DEFAULT_SEARCH_RADIUS;
        }
    }

    public static int getSearchStep() {
        try {
            return SEARCH_STEP.get();
        } catch (IllegalStateException ignored) {
            return DEFAULT_SEARCH_STEP;
        }
    }

    public static void onConfigLoad(ModConfigEvent event) {
        if (event == null || event.getConfig() == null
            || event.getConfig().getSpec() != COMMON_SPEC) {
            return;
        }
        if (!(event instanceof ModConfigEvent.Loading)
            && !(event instanceof ModConfigEvent.Reloading)) {
            return;
        }

        List<? extends String> raw;
        try {
            raw = BLACKLIST.get();
        } catch (IllegalStateException ignored) {
            raw = DEFAULT_BLACKLIST;
        }

        Set<ResourceLocation> rebuilt = parseBlacklist(raw);
        cachedBlacklist = rebuilt;

        boolean enabled;
        try {
            enabled = ENABLED.get();
        } catch (IllegalStateException ignored) {
            enabled = DEFAULT_ENABLED;
        }

        LOGGER.info("{} loaded; entries={}, enabled={}", LOG_PREFIX, rebuilt.size(), enabled);
    }

    private static Set<ResourceLocation> parseBlacklist(List<? extends String> raw) {
        if (raw == null || raw.isEmpty()) {
            return Set.of();
        }
        LinkedHashSet<ResourceLocation> out = new LinkedHashSet<>(raw.size());
        for (String entry : raw) {
            if (entry == null || entry.isEmpty()) {
                LOGGER.warn("{} invalid biome id in spawnBiomeBlacklist: <empty>", LOG_PREFIX);
                continue;
            }
            ResourceLocation parsed = ResourceLocation.tryParse(entry);
            if (parsed == null) {
                LOGGER.warn("{} invalid biome id in spawnBiomeBlacklist: {}", LOG_PREFIX, entry);
                continue;
            }
            out.add(parsed);
        }
        return Set.copyOf(out);
    }

    private static boolean isStringEntry(Object obj) {
        return Objects.nonNull(obj) && obj instanceof String;
    }
}
