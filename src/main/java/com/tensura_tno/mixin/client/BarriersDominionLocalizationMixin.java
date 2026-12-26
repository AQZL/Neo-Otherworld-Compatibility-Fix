package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.tensurabarriers.BarriersLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.tensurabarriers.events.DominionHandler", remap = false)
public abstract class BarriersDominionLocalizationMixin {
    @WrapOperation(method = "forget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            ordinal = 1, remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeLostSkill(String text, Operation<MutableComponent> original) {
        MutableComponent replacement = BarriersLocalization.createComponent(text);
        return replacement == null ? original.call(text) : replacement;
    }
}
