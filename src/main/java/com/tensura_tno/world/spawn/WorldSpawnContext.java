package com.tensura_tno.world.spawn;

import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

interface WorldSpawnContext {
    boolean isEnabled();

    boolean isTensuraLoaded();

    boolean isOverworld();

    ResourceLocation dimensionId();

    BlockPos getSharedSpawnPos();

    void setDefaultSpawnPos(BlockPos pos, float angle);

    ResourceLocation biomeIdAt(BlockPos pos);

    Set<ResourceLocation> blacklist();

    boolean isFlagDone();

    void markFlagDone();

    Optional<BlockPos> findSafeSpawn(BlockPos origin);

    int searchRadius();
}
