package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSceneProtection;
import com.tensura_tno.compat.greatsage.GreatSageServerAccess;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.BattleMode", remap = false)
public abstract class GreatSageBattleModeSecurityMixin {
    @Shadow(remap = false)
    public static int set(ServerPlayer player, boolean on, String skills) { throw new AssertionError("Mixin shadow"); }

    @Inject(method = "set(Lnet/minecraft/server/level/ServerPlayer;ZLjava/lang/String;)I",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeStart(ServerPlayer player, boolean on, String skills,
                                                 CallbackInfoReturnable<Integer> cir) {
        if (on && !GreatSageServerAccess.allowed(player)) {
            cir.setReturnValue(0);
        } else if (on) {
            GreatSageSceneProtection.resumeActions(player);
        }
    }

    @Inject(method = "onTick(Lnet/neoforged/neoforge/event/tick/PlayerTickEvent$Post;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeTick(PlayerTickEvent.Post event, CallbackInfo ci) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!GreatSageServerAccess.allowed(player)) {
            set(player, false, "");
            ci.cancel();
        } else if (GreatSageSceneProtection.guarded(player)) {
            ci.cancel();
        }
    }
}
