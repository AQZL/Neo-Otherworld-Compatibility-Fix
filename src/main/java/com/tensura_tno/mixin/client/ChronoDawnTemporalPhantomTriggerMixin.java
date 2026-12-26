package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.tensura_tno.compat.chronodawn.ChronoDawnSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.chronodawn.worldgen.spawning.TemporalPhantomSpawner", remap = false)
public abstract class ChronoDawnTemporalPhantomTriggerMixin {
    @WrapOperation(method = "checkAndSpawnPhantom", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/worldgen/spawning/TemporalPhantomSpawner;spawnTemporalPhantom(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V"))
    private static void tensuraTno$attemptPhantom(ServerLevel level, BlockPos center, Operation<Void> spawn,
            @Share("phantomAdded") LocalBooleanRef added) {
        added.set(ChronoDawnSpawn.attempt(() -> spawn.call(level, center)));
    }

    @ModifyExpressionValue(method = "spawnTemporalPhantom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tensuraTno$observePhantom(boolean added) {
        return ChronoDawnSpawn.observe(added);
    }

    @WrapWithCondition(method = "checkAndSpawnPhantom", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/data/BossSpawnData;markTemporalPhantomRoomSpawned(Lnet/minecraft/core/BlockPos;)V"))
    private static boolean tensuraTno$markAcceptedPhantom(@Coerce Object data, BlockPos center,
            @Share("phantomAdded") LocalBooleanRef added) {
        return added.get();
    }
}
