package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageServerAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.SageProgress", remap = false)
public abstract class GreatSageProgressSecurityMixin {
    @Inject(method = "unlock(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeUnlock(ServerPlayer player, String node, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) ci.cancel();
    }

    @Inject(method = "appraised(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/List;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeAppraisal(ServerPlayer player, List<Item> fresh, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) ci.cancel();
    }

    @Inject(method = "sawSpecies(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeSpecies(ServerPlayer player, String species, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) ci.cancel();
    }

    @Inject(method = "sawSkills(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/List;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$authorizeSkills(ServerPlayer player, List<String> skills, CallbackInfo ci) {
        if (!GreatSageServerAccess.allowed(player)) ci.cancel();
    }
}
