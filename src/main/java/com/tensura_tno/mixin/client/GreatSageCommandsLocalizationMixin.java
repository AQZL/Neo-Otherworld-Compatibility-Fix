package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.greatsage.GreatSageCommandLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.GreatSageCommands", remap = false)
public abstract class GreatSageCommandsLocalizationMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeGreatSageCommand(
            String text, Operation<MutableComponent> original) {
        MutableComponent translated = GreatSageCommandLocalization.createComponent(text);
        return translated != null ? translated : original.call(text);
    }
}
