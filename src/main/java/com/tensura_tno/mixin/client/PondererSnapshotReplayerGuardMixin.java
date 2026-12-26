package com.tensura_tno.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.nododiiiii.ponderer.neoforge.sticksnapshot.snapshot.SnapshotReplayer", remap = false)
public abstract class PondererSnapshotReplayerGuardMixin {
    @Inject(method = "replay(Lnet/minecraft/server/level/ServerPlayer;Lcom/nododiiiii/ponderer/neoforge/sticksnapshot/snapshot/BlockSnapshot;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void tensuraTno$rejectUnsafeWorldReplay(CallbackInfo ci) {
        ci.cancel();
    }
}
