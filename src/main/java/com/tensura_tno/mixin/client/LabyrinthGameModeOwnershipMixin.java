package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.LabyrinthGameModeGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class LabyrinthGameModeOwnershipMixin {
    @Shadow @Final protected ServerPlayer player;

    @Inject(method = "changeGameModeForPlayer", at = @At("HEAD"), require = 1)
    private void tensuraTno$releaseModeOwnership(GameType gameType, CallbackInfoReturnable<Boolean> cir) {
        LabyrinthGameModeGuard.onModeChange(player);
    }

    @Inject(method = "setGameModeForPlayer", at = @At("HEAD"), require = 1)
    private void tensuraTno$observeDirectAssignment(GameType gameType, GameType previousGameType, CallbackInfo ci) {
        if (player.connection != null) LabyrinthGameModeGuard.onModeAssignment(player);
    }
}
