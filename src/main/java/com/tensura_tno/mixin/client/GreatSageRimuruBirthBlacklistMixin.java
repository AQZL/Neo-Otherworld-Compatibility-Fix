package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.RimuruBirth", remap = false)
public abstract class GreatSageRimuruBirthBlacklistMixin {
    @Inject(method = "reborn(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), remap = false, require = 0)
    private static void tensuraTno$sendAuthoritativeBlacklist(ServerPlayer player, CallbackInfo ci) {
        GreatSageSkillBlacklist.sendSnapshot(player);
    }

    @ModifyArgs(method = "reborn(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At(value = "INVOKE", target = "Ldev/dedek/greatsage/network/RimuruBirthPayload;<init>(Ljava/util/List;)V"),
            remap = false, require = 0)
    private static void tensuraTno$filterBirthDisplay(Args args) {
        args.set(0, GreatSageSkillBlacklist.filterKeys(args.get(0)));
    }
}
