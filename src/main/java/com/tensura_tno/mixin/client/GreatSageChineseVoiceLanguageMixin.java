package com.tensura_tno.mixin.client;

import dev.dedek.greatsage.client.voice.VoiceLanguage;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.voice.VoiceLanguage", remap = false)
public abstract class GreatSageChineseVoiceLanguageMixin {
    @Shadow @Final @Mutable
    private static VoiceLanguage[] $VALUES;

    @Unique
    private static VoiceLanguage tensuraTno$chinese;

    @Inject(method = "<clinit>()V", at = @At("TAIL"), remap = false, require = 0)
    private static void tensuraTno$appendChinese(CallbackInfo ci) {
        for (VoiceLanguage language : $VALUES) {
            if ("zh".equalsIgnoreCase(language.code())) {
                tensuraTno$chinese = language;
                return;
            }
        }
        int ordinal = $VALUES.length;
        tensuraTno$chinese = GreatSageVoiceLanguageConstructorInvoker.tensuraTno$createLanguage(
                "CHINESE", ordinal, "zh", "中文（普通话）", "model-cn",
                "https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip", 43_898_754L,
                List.of("大贤者", "贤者", "拉斐尔"));
        VoiceLanguage[] expanded = Arrays.copyOf($VALUES, ordinal + 1);
        expanded[ordinal] = tensuraTno$chinese;
        $VALUES = expanded;
    }

    @ModifyVariable(method = {"byCode(Ljava/lang/String;)Ldev/dedek/greatsage/client/voice/VoiceLanguage;",
            "known(Ljava/lang/String;)Z"}, at = @At("HEAD"), argsOnly = true, ordinal = 0,
            remap = false, require = 0)
    private static String tensuraTno$normalizeChineseCode(String code) {
        if (code == null) return null;
        String normalized = code.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        return normalized.equals("zh") || normalized.startsWith("zh-") ? "zh" : code;
    }

    @Inject(method = "suggested()Ldev/dedek/greatsage/client/voice/VoiceLanguage;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$suggestChinese(CallbackInfoReturnable<VoiceLanguage> cir) {
        String gameLanguage = Minecraft.getInstance().options.languageCode;
        if (tensuraTno$chinese != null && "zh".equals(tensuraTno$normalizeChineseCode(gameLanguage))) {
            cir.setReturnValue(tensuraTno$chinese);
        }
    }
}
