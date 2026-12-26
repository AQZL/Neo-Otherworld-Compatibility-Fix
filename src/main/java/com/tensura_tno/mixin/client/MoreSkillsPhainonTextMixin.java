package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.regex.Pattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.client.fx.phainon.PhainonText", remap = false)
public abstract class MoreSkillsPhainonTextMixin {
    @Unique private static final Pattern tensuraTno$formatting = Pattern.compile("§[0-9a-fk-orA-FK-OR]");

    @WrapOperation(method = "clean(Ljava/lang/String;)Ljava/lang/String;",
            at = @At(value = "INVOKE", target = "Ljava/lang/String;replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"),
            require = 0, remap = false)
    private static String tensuraTno$stripCodes(String text, String regex, String replacement, Operation<String> original) {
        if (!tensuraTno$formatting.pattern().equals(regex) || !replacement.isEmpty()) {
            return original.call(text, regex, replacement);
        }
        return text.indexOf('§') < 0 ? text : tensuraTno$formatting.matcher(text).replaceAll("");
    }
}
