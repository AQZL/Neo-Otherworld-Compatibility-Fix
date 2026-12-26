package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "com.chronodawn.worldgen.spawning.ChronosWardenSpawner",
        "com.chronodawn.worldgen.spawning.TimeTyrantSpawner"
}, remap = false)
public abstract class ChronoDawnBossDoorTriggerMixin {
    @ModifyExpressionValue(method = "spawnOnDoorOpen", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tensuraTno$keepDoorAvailable(boolean added, @Cancellable CallbackInfo ci) {
        if (!added) ci.cancel();
        return added;
    }
}
