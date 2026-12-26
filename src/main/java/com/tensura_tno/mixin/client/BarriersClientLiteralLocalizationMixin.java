package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.tensurabarriers.BarriersLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "com.tensurabarriers.client.AllyPanel",
        "com.tensurabarriers.client.BarrierClientCommands",
        "com.tensurabarriers.client.ClientBarrierPerf",
        "com.tensurabarriers.client.BarrierEditorScreen",
        "com.tensurabarriers.client.BarrierEditorScreen$1",
        "com.tensurabarriers.client.BarrierEditorScreen$2",
        "com.tensurabarriers.client.BarrierEditorScreen$3",
        "com.tensurabarriers.client.PresetBankScreen",
        "com.tensurabarriers.client.PresetCodeEntryScreen",
        "com.tensurabarriers.client.PresetImportScreen",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen$1",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen$2",
        "com.tensurabarriers.client.anchor.BarrierAnchorScreen$3"
}, remap = false)
public abstract class BarriersClientLiteralLocalizationMixin {
    @WrapOperation(method = {"*", "<init>"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeBarrierLabel(
            String text, Operation<MutableComponent> original) {
        MutableComponent replacement = BarriersLocalization.createComponent(text);
        return replacement == null ? original.call(text) : replacement;
    }
}
