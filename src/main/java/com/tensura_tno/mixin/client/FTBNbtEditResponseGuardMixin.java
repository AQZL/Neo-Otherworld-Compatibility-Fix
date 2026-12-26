package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.FtbNbtEditGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftblibrary.nbtedit.NBTEditResponseHandlers", remap = false)
public abstract class FTBNbtEditResponseGuardMixin {
    @Inject(method = "handleResponse(Ljava/lang/String;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void tensuraTno$validateNbtEdit(String type, ServerPlayer player, CompoundTag info,
                                          CompoundTag tag, CallbackInfo ci) {
        if (!FtbNbtEditGuard.mayEdit(player)) ci.cancel();
    }
}
