package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.AssessOverlay", remap = false)
public abstract class GreatSageAssessHintMixin {
    @WrapOperation(method = "readouts(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIF)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$singleKeyHint(String key, Operation<MutableComponent> original) {
        if ("greatsage.assess.idle".equals(key) || "greatsage.assess.hold".equals(key)) {
            Component boundKey = GreatSageKeysAccessor.tensuraTno$assessmentKey().getTranslatedKeyMessage();
            return Component.translatable("tensura_tno." + key, boundKey);
        }
        return original.call(key);
    }
}
