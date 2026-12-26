package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.localization.BarriersClientLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.tensurabarriers.client.BarrierGuideScreen", remap = false)
public abstract class BarriersGuideLocalizationMixin {
    @WrapOperation(method = {"<init>", "init", "lineHeight", "render"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeGuideLiteral(
            String text, Operation<MutableComponent> original) {
        return original.call(tensuraTno$localizeGuide(text));
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I",
            remap = true), index = 1, remap = false, require = 0)
    private String tensuraTno$localizeGuideHeading(String text) {
        return tensuraTno$localizeGuide(text);
    }

    @ModifyArg(method = "renderBookmarks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;",
            remap = true), index = 0, remap = false, require = 0)
    private String tensuraTno$localizeBookmarkBeforeClipping(String text) {
        return tensuraTno$localizeGuide(text);
    }

    @Unique
    private static String tensuraTno$localizeGuide(String text) {
        int row = text.indexOf("§r: ");
        boolean compositeRow = row >= 0 && (text.startsWith("§b") || text.startsWith("  §b"));
        String translated = BarriersClientLocalization.localize(text);
        if (!translated.equals(text)
                && !(compositeRow && translated.startsWith(text.substring(0, row + 4)))) {
            return translated;
        }
        if (compositeRow) {
            return tensuraTno$localizeGuide(text.substring(0, row)) + "§r: "
                    + tensuraTno$localizeGuideParts(text.substring(row + 4));
        }
        if (text.startsWith("mastered: ")) {
            return BarriersClientLocalization.localize("mastered: ")
                    + tensuraTno$localizeGuideParts(text.substring("mastered: ".length()));
        }
        for (String separator : new String[]{" | ", ", "}) {
            if (text.contains(separator)) {
                String[] parts = text.split(java.util.regex.Pattern.quote(separator), -1);
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = tensuraTno$localizeGuide(parts[i]);
                }
                return String.join(separator, parts);
            }
        }
        int prefix = text.startsWith("  §") ? 2 : 0;
        while (prefix + 1 < text.length() && text.charAt(prefix) == '§') {
            prefix += 2;
        }
        int end = text.endsWith("§r") ? text.length() - 2 : text.length();
        if ((prefix > 0 || end < text.length()) && prefix < end) {
            return text.substring(0, prefix) + tensuraTno$localizeGuide(text.substring(prefix, end))
                    + text.substring(end);
        }
        return text;
    }

    @Unique
    private static String tensuraTno$localizeGuideParts(String text) {
        for (String separator : new String[]{" | ", ", "}) {
            if (text.contains(separator)) {
                String[] parts = text.split(java.util.regex.Pattern.quote(separator), -1);
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = tensuraTno$localizeGuideParts(parts[i]);
                }
                return String.join(separator, parts);
            }
        }
        return tensuraTno$localizeGuide(text);
    }
}
