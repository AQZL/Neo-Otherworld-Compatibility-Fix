package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.tensurabarriers.BarriersLocalization;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.tensurabarriers.events.PresetShareService", remap = false)
public abstract class BarriersShareLocalizationMixin {
    @WrapOperation(method = {"share", "claimShareWindow", "preview"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeShareFeedback(String text, Operation<MutableComponent> original) {
        return tensuraTno$translate(text, original);
    }

    @WrapOperation(method = "sendExport", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            ordinal = 0, remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$preserveExportName(String text, Operation<MutableComponent> original) {
        String suffix = " export ";
        return text.endsWith(suffix)
                ? Component.translatableWithFallback("tensura_tno.compat.tensurabarriers.common.share.export_label",
                        "%1$s export ", text.substring(0, text.length() - suffix.length()))
                : original.call(text);
    }

    @WrapOperation(method = "sendExport", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 1, remap = true),
            @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 2, remap = true)
    }, remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeExportActions(String text, Operation<MutableComponent> original) {
        return tensuraTno$translate(text, original);
    }

    @WrapOperation(method = "broadcastLink", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 0, remap = true),
            @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 1, remap = true),
            @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 3, remap = true)
    }, remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeShareAnnouncement(String text, Operation<MutableComponent> original) {
        return tensuraTno$translate(text, original);
    }

    @Unique
    private static MutableComponent tensuraTno$translate(String text, Operation<MutableComponent> original) {
        MutableComponent replacement = BarriersLocalization.createComponent(text);
        return replacement == null ? original.call(text) : replacement;
    }
}
