package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.client.compat.MoreSkillsVfxFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.client.fx.ClientVfxGate", remap = false)
public abstract class MoreSkillsVfxGateMixin {
    @WrapMethod(method = "allowed(Ljava/lang/String;)Z", require = 0)
    private static boolean tensuraTno$reuseDecision(String id, Operation<Boolean> original) {
        return MoreSkillsVfxFrame.allowed(id, original);
    }
}
