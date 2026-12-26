package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageServerAccess;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.AssessTracker", remap = false)
public abstract class GreatSageAssessTrackerSecurityMixin {
    @Shadow(remap = false)
    public static void setActive(ServerPlayer player, boolean active) { throw new AssertionError("Mixin shadow"); }

    @Inject(method = "setActive(Lnet/minecraft/server/level/ServerPlayer;Z)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeStart(ServerPlayer player, boolean active, CallbackInfo ci) {
        if (active && !GreatSageServerAccess.allowed(player)) {
            setActive(player, false);
            ci.cancel();
        }
    }

    @Inject(method = "push(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeRefresh(ServerPlayer player, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) {
            setActive(player, false);
            ci.cancel();
        }
    }
}
