package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.greatsage.GreatSageAnalysisTraining;
import com.tensura_tno.compat.greatsage.GreatSageAnalysisCycle;
import dev.dedek.greatsage.server.AnalysisManager;
import dev.dedek.greatsage.server.SageProgress;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.AnalysisManager", remap = false)
public abstract class GreatSageAnalysisTrainingMixin {
    @Shadow(remap = false)
    private static ListTag slots(ServerPlayer player) { throw new AssertionError("Mixin shadow"); }

    @Shadow(remap = false)
    private static void autoAnalysis(ServerPlayer player) { throw new AssertionError("Mixin shadow"); }

    @Inject(method = "start(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$startTraining(ServerPlayer player, String id, CallbackInfo ci) {
        GreatSageAnalysisTraining.start(player, id, slots(player));
        ci.cancel();
    }

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$continueTraining(ServerPlayer player, CallbackInfo ci) {
        if (GreatSageAnalysisTraining.tick(player, slots(player))) autoAnalysis(player);
        ci.cancel();
    }

    @Inject(method = "setShare(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$validateShare(ServerPlayer player, String id, int share, CallbackInfo ci) {
        if (GreatSageAnalysisTraining.allowed(player)) {
            GreatSageAnalysisCycle.allocate(slots(player), id, share, SageProgress.budget(player));
            AnalysisManager.sync(player, "", "");
        }
        ci.cancel();
    }

    @Inject(method = "even(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$shareOneBudget(ServerPlayer player, CallbackInfo ci) {
        GreatSageAnalysisCycle.rebalance(slots(player), SageProgress.budget(player));
        ci.cancel();
    }

    @WrapOperation(method = "sync(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Ljava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Ldev/dedek/greatsage/server/SageProgress;failureChance(Lnet/minecraft/server/level/ServerPlayer;)D"), require = 0)
    private static double tensuraTno$noInstantMasteryFailure(ServerPlayer player, Operation<Double> original) {
        return 0;
    }
}
