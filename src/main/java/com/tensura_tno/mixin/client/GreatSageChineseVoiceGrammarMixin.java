package com.tensura_tno.mixin.client;

import com.tensura_tno.client.localization.GreatSageChineseVoiceBridge;
import com.tensura_tno.compat.greatsage.GreatSageChineseVoice;
import dev.dedek.greatsage.client.voice.VoiceGrammar;
import dev.dedek.greatsage.client.voice.VoiceLanguage;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.voice.VoiceGrammar", remap = false)
public abstract class GreatSageChineseVoiceGrammarMixin {
    @Shadow private static List<String> wakeWords(VoiceLanguage language) { throw new AssertionError(); }
    @Shadow private static List<String> speciesNames() { throw new AssertionError(); }

    @Inject(method = "isWake(Ljava/lang/String;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$chineseWake(String heard, CallbackInfoReturnable<Boolean> cir) {
        VoiceLanguage language = VoiceLanguage.current();
        if ("zh".equals(language.code())) cir.setReturnValue(GreatSageChineseVoice.isWake(heard, wakeWords(language)));
    }

    @Inject(method = "stripWake(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$stripChineseWake(String heard, CallbackInfoReturnable<String> cir) {
        VoiceLanguage language = VoiceLanguage.current();
        if ("zh".equals(language.code())) cir.setReturnValue(GreatSageChineseVoice.stripWake(heard, wakeWords(language)));
    }

    @Inject(method = "parse(Ljava/lang/String;Lnet/minecraft/client/player/LocalPlayer;)Ldev/dedek/greatsage/client/voice/VoiceGrammar$Match;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$parseChinese(String heard, LocalPlayer player, CallbackInfoReturnable<VoiceGrammar.Match> cir) {
        VoiceLanguage language = VoiceLanguage.current();
        if ("zh".equals(language.code())) {
            cir.setReturnValue(GreatSageChineseVoiceBridge.parse(heard, player, wakeWords(language), speciesNames()));
        }
    }

    @Inject(method = "fullJson(Lnet/minecraft/client/player/LocalPlayer;)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$skipEnglishGrammarForChinese(LocalPlayer player, CallbackInfoReturnable<String> cir) {
        if ("zh".equals(VoiceLanguage.current().code())) cir.setReturnValue("[]");
    }
}
