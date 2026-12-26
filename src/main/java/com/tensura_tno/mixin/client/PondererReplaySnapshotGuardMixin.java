package com.tensura_tno.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.nododiiiii.ponderer.neoforge.sticksnapshot.network.ReplaySnapshotPacket", remap = false)
public abstract class PondererReplaySnapshotGuardMixin {
    @Inject(method = "handle(Lcom/nododiiiii/ponderer/neoforge/sticksnapshot/network/ReplaySnapshotPacket;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void tensuraTno$rejectSnapshotReplayPacket(CallbackInfo ci) {
        ci.cancel();
    }
}
