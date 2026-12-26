package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSceneProtection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.SceneGuard", remap = false)
public abstract class GreatSageSceneGuardSecurityMixin {
    @Inject(method = "expect(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$serverWindow(ServerPlayer player, CallbackInfo ci) {
        GreatSageSceneProtection.expect(player);
        ci.cancel();
    }

    @Inject(method = "report(Lnet/minecraft/server/level/ServerPlayer;Z)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$clientCannotExtend(ServerPlayer player, boolean active, CallbackInfo ci) {
        GreatSageSceneProtection.report(player, active);
        ci.cancel();
    }

    @Inject(method = "guarded(Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$serverProtection(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(GreatSageSceneProtection.guarded(entity));
    }
}
