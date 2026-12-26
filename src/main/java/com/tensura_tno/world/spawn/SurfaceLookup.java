package com.tensura_tno.world.spawn;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public interface SurfaceLookup {
    default boolean isWithinBorder(int x, int z) {
        return true;
    }

    default boolean isLoaded(int x, int z) {
        return true;
    }

    default boolean mayHaveSafeLand(int x, int y, int z, Set<ResourceLocation> blacklist) {
        return true;
    }

    BlockPos surfaceAt(int x, int z);

    int minBuildHeight();

    int maxBuildHeight();

    boolean isStandable(BlockPos pos);
}
