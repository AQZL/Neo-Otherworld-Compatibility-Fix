package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.localization.GreatSageUiLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.VoiceLanguageScreen", remap = false)
public class GreatSageVoiceScreenLocalizationMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 0, remap = true),
            remap = false, require = 0)
    private MutableComponent tensura_tno$localizeVoiceHeading(String text, Operation<MutableComponent> original) {
        MutableComponent translated = GreatSageUiLocalization.createComponent(text);
        return translated != null ? translated : original.call(text);
    }
}
