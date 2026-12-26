package com.tensura_tno.world.spawn;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;

public final class SafeSpawnFinder {
    public static final long SEARCH_TIMEOUT_WARN_MS = 200L;
    static final int MAX_CHUNK_LOADS = 8;

    static final int MAX_RINGS = 64;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String LOG_PREFIX = "[TensuraTNO][SafeSpawnFinder]";

    private SafeSpawnFinder() {
    }

    public static Optional<BlockPos> findSafeSpawn(ServerLevel level, BlockPos origin, int radius, int step,
                                                   Set<ResourceLocation> blacklist) {
        return findSafeSpawn(toBiomeLookup(level), toSurfaceLookup(level), origin, radius, step, blacklist);
    }

    public static Optional<BlockPos> findSafeSpawnFast(ServerLevel level, BlockPos origin, int radius, int step,
                                                       Set<ResourceLocation> blacklist) {
        return findSafeSpawn(level, origin, radius, step, blacklist);
    }

    static Optional<BlockPos> findSafeSpawn(BiomeLookup biomes, SurfaceLookup terrain,
                                            BlockPos origin, int radius, int step,
                                            Set<ResourceLocation> blacklist) {
        long start = System.nanoTime();
        int loads = 0;
        int spacing = step > 0 ? Math.max(step, Math.ceilDiv(radius, MAX_RINGS)) : step;
        Iterator<int[]> it = spiralIterator(origin.getX(), origin.getZ(), radius, spacing);
        try {
            while (it.hasNext()) {
                int[] point = it.next();
                int x = point[0], z = point[1];
                if (!terrain.isWithinBorder(x, z)) {
                    continue;
                }
                boolean loaded = terrain.isLoaded(x, z);
                if (!loaded) {
                    if (loads >= MAX_CHUNK_LOADS || !terrain.mayHaveSafeLand(x, origin.getY(), z, blacklist)) {
                        continue;
                    }
                    loads++;
                }
                BlockPos pos = surfacePos(terrain, x, z);
                if (isSafePosition(biomes, terrain, pos, blacklist)) {
                    return Optional.of(pos);
                }
                if (!loaded) {
                    Optional<BlockPos> nearby = checkSameChunk(biomes, terrain, origin, radius, x, z, blacklist);
                    if (nearby.isPresent()) {
                        return nearby;
                    }
                }
            }
            return Optional.empty();
        } finally {
            long elapsed = (System.nanoTime() - start) / 1_000_000L;
            if (elapsed > SEARCH_TIMEOUT_WARN_MS) {
                LOGGER.warn("{} safe-spawn search took {}ms (radius={}, step={}, requested chunks={})",
                        LOG_PREFIX, elapsed, radius, spacing, loads);
            }
        }
    }

    private static Optional<BlockPos> checkSameChunk(BiomeLookup biomes, SurfaceLookup terrain,
                                                     BlockPos origin, int radius, int x, int z,
                                                     Set<ResourceLocation> blacklist) {
        for (int cx = (x & ~15) + 2; cx < (x & ~15) + 16; cx += 4) {
            for (int cz = (z & ~15) + 2; cz < (z & ~15) + 16; cz += 4) {
                if ((cx == x && cz == z) || Math.abs(cx - origin.getX()) > radius
                        || Math.abs(cz - origin.getZ()) > radius || !terrain.isWithinBorder(cx, cz)) {
                    continue;
                }
                BlockPos pos = surfacePos(terrain, cx, cz);
                if (isSafePosition(biomes, terrain, pos, blacklist)) {
                    return Optional.of(pos);
                }
            }
        }
        return Optional.empty();
    }

    static Iterator<int[]> spiralIterator(int cx, int cz, int radius, int step) {
        return new SquareSpiralIterator(cx, cz, radius, step);
    }

    static BlockPos surfacePos(ServerLevel level, int x, int z) {
        return surfacePos(toSurfaceLookup(level), x, z);
    }

    static BlockPos surfacePos(SurfaceLookup lookup, int x, int z) {
        return lookup.surfaceAt(x, z);
    }

    static boolean isSafePosition(ServerLevel level, BlockPos surface, Set<ResourceLocation> blacklist) {
        return isSafePosition(toBiomeLookup(level), toSurfaceLookup(level), surface, blacklist);
    }

    static boolean isSafePosition(BiomeLookup biomeLookup, SurfaceLookup surfaceLookup,
                                  BlockPos surface, Set<ResourceLocation> blacklist) {
        int y = surface.getY();
        if (y <= surfaceLookup.minBuildHeight() || y >= surfaceLookup.maxBuildHeight() - 1) {
            return false;
        }
        ResourceLocation biome = biomeLookup.biomeAt(surface);
        if (biome == null || blacklist.contains(biome)) {
            return false;
        }
        return surfaceLookup.isStandable(surface);
    }

    private static BiomeLookup toBiomeLookup(ServerLevel level) {
        return pos -> {
            Holder<Biome> holder = level.getBiome(pos);
            return holder.unwrapKey().map(key -> key.location()).orElse(null);
        };
    }

    private static SurfaceLookup toSurfaceLookup(ServerLevel level) {
        return new SurfaceLookup() {
            @Override
            public boolean isWithinBorder(int x, int z) {
                return level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5);
            }

            @Override
            public boolean isLoaded(int x, int z) {
                return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
            }

            @Override
            public boolean mayHaveSafeLand(int x, int y, int z, Set<ResourceLocation> blacklist) {
                int probeY = Math.max(level.getSeaLevel() + 1, y);
                Holder<Biome> biome = level.getUncachedNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(probeY), QuartPos.fromBlock(z));
                return !biome.is(BiomeTags.IS_OCEAN)
                        && biome.unwrapKey().filter(key -> !blacklist.contains(key.location())).isPresent();
            }

            @Override
            public BlockPos surfaceAt(int x, int z) {
                int y = level.getChunk(x >> 4, z >> 4)
                        .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
                return new BlockPos(x, y, z);
            }

            @Override
            public int minBuildHeight() {
                return level.getMinBuildHeight();
            }

            @Override
            public int maxBuildHeight() {
                return level.getMaxBuildHeight();
            }

            @Override
            public boolean isStandable(BlockPos pos) {
                BlockPos below = pos.below();
                BlockState belowState = level.getBlockState(below);
                if (belowState.isAir()) {
                    return false;
                }
                FluidState belowFluid = belowState.getFluidState();
                if (!belowFluid.isEmpty()) {
                    return false;
                }
                if (!belowState.isFaceSturdy(level, below, Direction.UP)) {
                    return false;
                }
                BlockState feetState = level.getBlockState(pos);
                if (!feetState.isAir()) {
                    return false;
                }
                BlockState headState = level.getBlockState(pos.above());
                return headState.isAir();
            }
        };
    }

    private static final class SquareSpiralIterator implements Iterator<int[]> {
        private final int cx;
        private final int cz;
        private final int radius;
        private final int step;

        private final boolean ringsDisabled;

        private boolean emittedCenter;
        private int layer;
        private int edge;
        private int idx;

        SquareSpiralIterator(int cx, int cz, int radius, int step) {
            this.cx = cx;
            this.cz = cz;
            this.radius = radius;
            this.step = step;

            this.ringsDisabled = step <= 0;
            this.emittedCenter = false;
            this.layer = 1;
            this.edge = 0;
            this.idx = 0;
        }

        @Override
        public boolean hasNext() {
            if (!emittedCenter) {
                return true;
            }
            if (ringsDisabled) {
                return false;
            }

            return (long) layer * (long) step <= radius;
        }

        @Override
        public int[] next() {
            if (!emittedCenter) {
                emittedCenter = true;
                return new int[] { cx, cz };
            }
            if (ringsDisabled || (long) layer * (long) step > radius) {
                throw new NoSuchElementException();
            }

            int r = layer;
            int dx;
            int dz;
            switch (edge) {
                case 0:
                    dx = r;
                    dz = -r + 1 + idx;
                    break;
                case 1:
                    dx = r - 1 - idx;
                    dz = r;
                    break;
                case 2:
                    dx = -r;
                    dz = r - 1 - idx;
                    break;
                case 3:
                    dx = -r + 1 + idx;
                    dz = -r;
                    break;
                default:
                    throw new IllegalStateException("unexpected edge index: " + edge);
            }

            int x = cx + dx * step;
            int z = cz + dz * step;

            idx++;
            if (idx >= 2 * r) {
                idx = 0;
                edge++;
                if (edge >= 4) {
                    edge = 0;
                    layer++;
                }
            }
            return new int[] { x, z };
        }
    }
}
