package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.ReincarnationGrants", remap = false)
public abstract class GreatSageReincarnationAnnouncementBlacklistMixin {
    @ModifyArgs(method = "reply(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Ldev/dedek/greatsage/network/ReincarnationGrantPayload;<init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"),
            remap = false, require = 0)
    private static void tensuraTno$skipDisabledGrantDisplay(Args args) {
        String skill = args.get(0);
        String intended = args.get(1);
        if (GreatSageSkillBlacklist.disabledKey(skill)) {
            args.set(0, "");
            args.set(2, "");

            if (!"folly".equals(intended)) args.set(1, "");
        } else if (!"folly".equals(intended) && GreatSageSkillBlacklist.disabledKey(intended)) {
            args.set(1, skill);
        }
    }
}
