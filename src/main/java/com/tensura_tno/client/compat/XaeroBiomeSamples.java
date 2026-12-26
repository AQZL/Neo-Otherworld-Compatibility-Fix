package com.tensura_tno.client.compat;

import java.util.Arrays;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;

public final class XaeroBiomeSamples {
    private static final int SLOTS = 32 * 4;
    private final long[] positions = new long[SLOTS];
    private final Biome[] biomes = new Biome[SLOTS];
    private final ColorResolver[] resolvers = new ColorResolver[SLOTS];
    private final int[] colors = new int[SLOTS];
    private Registry<Biome> lastRegistry;
    private ResourceKey<Biome> lastKey;
    private Biome lastBiome;
    private boolean blending;

    public void begin(boolean blending) {
        this.blending = blending;
        lastRegistry = null;
        lastKey = null;
        lastBiome = null;
        Arrays.fill(biomes, null);
    }

    public Biome lookup(Registry<Biome> registry, ResourceKey<Biome> key) {
        if (!blending) return registry.get(key);
        if (registry == lastRegistry && key == lastKey) return lastBiome;
        Biome biome = registry.get(key);
        lastRegistry = registry;
        lastKey = key;
        lastBiome = biome;
        return biome;
    }

    public int sample(ColorResolver resolver, Biome biome, double x, double z) {
        if (!blending || (resolver != BiomeColors.GRASS_COLOR_RESOLVER
                && resolver != BiomeColors.FOLIAGE_COLOR_RESOLVER
                && resolver != BiomeColors.WATER_COLOR_RESOLVER)
                || x != (int) x || z != (int) z) {
            return resolver.getColor(biome, x, z);
        }
        int slot = ((int) x & 31) | (((int) z & 3) << 5);
        long position = (long) (int) x << 32 | (int) z & 0xffffffffL;
        if (biomes[slot] == biome && positions[slot] == position && resolvers[slot] == resolver) {
            return colors[slot];
        }
        int color = resolver.getColor(biome, x, z);
        positions[slot] = position;
        biomes[slot] = biome;
        resolvers[slot] = resolver;
        colors[slot] = color;
        return color;
    }
}
