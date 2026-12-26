package com.tensura_tno.mixin.client;

import com.mojang.brigadier.context.CommandContext;
import com.tensura_tno.compat.stextras.SkillLockEligibility;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.crypticdev.stextras.command.player.PlayerCommands", remap = false)
public abstract class BlessingBearerLockCommandMixin {
    @Inject(method = "handleLockedSkillLock", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tno$rejectBeforeGrant(CommandContext<CommandSourceStack> context, ServerPlayer player,
                                              ResourceLocation id, CallbackInfoReturnable<Integer> cir) {
        if (SkillLockEligibility.BLESSING_BEARER.equals(id)) {
            context.getSource().sendFailure(Component.translatable("stextras.skill_lock.cannot_lock.generic"));
            cir.setReturnValue(0);
        }
    }
}
