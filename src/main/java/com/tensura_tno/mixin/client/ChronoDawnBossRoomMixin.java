package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.chronodawn.worldgen.processors.BossRoomProtectionProcessor", remap = false)
public abstract class ChronoDawnBossRoomMixin {
    @Shadow public static void registerPendingProtections(ServerLevel level) { throw new AssertionError(); }

    @ModifyExpressionValue(method = "processBlock", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/worldgen/processors/BossRoomProtectionProcessor$PlacementIdContext;getOrCreatePlacementId(Lnet/minecraft/core/BlockPos;)J"))
    private long tensuraTno$pairByTemplate(long guessedId, @Local(argsOnly = true, ordinal = 0) BlockPos origin) {
        return origin.asLong();
    }

    @Redirect(method = "registerPendingProtections", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;hasChunk(II)Z"))
    private static boolean tensuraTno$registerWithoutLoadingChunks(ServerLevel level, int x, int z) {
        return true;
    }

    @Inject(method = "processPendingMarkersImmediate", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$pairImmediateMarkersByTemplate(ServerLevel level, CallbackInfo ci) {
        registerPendingProtections(level);
        ci.cancel();
    }
}
