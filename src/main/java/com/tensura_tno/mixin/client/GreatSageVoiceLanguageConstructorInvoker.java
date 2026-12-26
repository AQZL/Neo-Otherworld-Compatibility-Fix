package com.tensura_tno.mixin.client;

import dev.dedek.greatsage.client.voice.VoiceLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.voice.VoiceLanguage", remap = false)
public interface GreatSageVoiceLanguageConstructorInvoker {
    @Invoker(value = "<init>", remap = false)
    static VoiceLanguage tensuraTno$createLanguage(String name, int ordinal, String code, String label,
                                                   String folder, String url, long size, List<String> wakeWords) {
        throw new AssertionError("Mixin not applied");
    }
}
