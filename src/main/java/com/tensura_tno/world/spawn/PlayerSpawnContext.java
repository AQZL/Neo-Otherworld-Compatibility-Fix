package com.tensura_tno.world.spawn;

import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

interface PlayerSpawnContext {
    boolean isEnabled();

    boolean isTensuraLoaded();

    boolean isOverworld();

    ResourceLocation dimensionId();

    boolean isPersistentFlagSet();

    void setPersistentFlag();

    boolean hasRespawnPosition();

    BlockPos blockPosition();

    void teleportTo(double x, double y, double z);

    ResourceLocation biomeIdAt(BlockPos pos);

    Set<ResourceLocation> blacklist();

    Optional<BlockPos> findSafeSpawn(BlockPos origin);

    int searchRadius();

    String playerName();
}
