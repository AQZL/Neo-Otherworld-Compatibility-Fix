package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageVoiceArguments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.VoiceService$Answer", remap = false)
public abstract class GreatSageVoiceAnswerChineseMixin {
    @ModifyVariable(method = "arg(Ljava/lang/String;)Ldev/dedek/greatsage/server/VoiceService$Answer;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private String tensuraTno$translateRegistryArgument(String argument) {
        return GreatSageVoiceArguments.replyArgument(argument);
    }
}
