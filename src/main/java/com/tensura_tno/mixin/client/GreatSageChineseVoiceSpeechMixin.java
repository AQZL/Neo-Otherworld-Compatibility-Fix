package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.localization.GreatSageChineseRecognizer;
import com.tensura_tno.compat.greatsage.GreatSageChineseVoice;
import dev.dedek.greatsage.client.voice.VoiceLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.reflect.Constructor;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.voice.VoiceSpeech", remap = false)
public abstract class GreatSageChineseVoiceSpeechMixin {
    @WrapOperation(method = "open(Ljava/lang/String;)Z", at = @At(value = "INVOKE",
            target = "Ljava/lang/reflect/Constructor;newInstance([Ljava/lang/Object;)Ljava/lang/Object;"),
            remap = false, require = 0)
    private static Object tensuraTno$mandarinRecognizer(Constructor<?> constructor, Object[] args,
                                                      Operation<Object> original) throws ReflectiveOperationException {
        return "zh".equals(VoiceLanguage.current().code())
                ? GreatSageChineseRecognizer.create(constructor, args) : original.call(constructor, args);
    }

    @Inject(method = "confidence(Ljava/lang/String;)D", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private static void tensuraTno$mandarinConfidence(String json, CallbackInfoReturnable<Double> cir) {
        if ("zh".equals(VoiceLanguage.current().code())) cir.setReturnValue(GreatSageChineseVoice.confidence(json));
    }
}
