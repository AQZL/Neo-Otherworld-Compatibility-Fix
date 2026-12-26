package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.chronodawn.worldgen.spawning.TimeGuardianSpawner", remap = false)
public abstract class ChronoDawnTimeGuardianTriggerMixin {
    @WrapOperation(method = "checkAndSpawnGuardians", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/worldgen/spawning/TimeGuardianSpawner;spawnTimeGuardian(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean tensuraTno$oneAttemptPerTower(ServerLevel level, BlockPos pos, Operation<Boolean> spawn,
            @Share("towerAttempts") LocalRef<Set<BlockPos>> attempts) {
        if (attempts.get() == null) attempts.set(new HashSet<>());
        return attempts.get().add(pos) && spawn.call(level, pos);
    }

    @ModifyExpressionValue(method = "spawnTimeGuardian", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tensuraTno$reportGuardianResult(boolean added,
            @Cancellable CallbackInfoReturnable<Boolean> cir) {
        if (!added) cir.setReturnValue(false);
        return added;
    }
}
