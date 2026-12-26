package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.SkillAnnouncer", remap = false)
public abstract class GreatSageSkillAnnouncerBlacklistMixin {
    @Inject(method = "send(Lnet/minecraft/server/level/ServerPlayer;Lio/github/manasmods/manascore/skill/api/ManasSkill;Z)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$skipDisabledSkill(ServerPlayer player, ManasSkill skill, boolean respectGrace,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (GreatSageSkillBlacklist.disabled(skill)) cir.setReturnValue(false);
    }
}
