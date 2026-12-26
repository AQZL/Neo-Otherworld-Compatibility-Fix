package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.LabyrinthGameModeGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class LabyrinthPlayerGameModeMixin {
    @Inject(
            method = "changeDimension",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setServerLevel(Lnet/minecraft/server/level/ServerLevel;)V", shift = At.Shift.AFTER),
            require = 1
    )
    private void tensuraTno$restoreBeforeDestinationRules(DimensionTransition transition, CallbackInfoReturnable<Entity> cir) {
        LabyrinthGameModeGuard.restoreOutsideLabyrinth((ServerPlayer) (Object) this);
    }

    @Inject(
            method = "restoreFrom",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;onPlayerClone(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/player/Player;Z)V", remap = false),
            require = 1
    )
    private void tensuraTno$restoreBeforeCloneRules(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo ci) {
        LabyrinthGameModeGuard.restoreOutsideLabyrinth((ServerPlayer) (Object) this);
    }
}
