package com.tensura_tno.client.localization;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Map;

public final class GreatSageUiLocalization {
    private static final Map<String, String> TRANSLATION_KEYS = Map.ofEntries(
            Map.entry("English", "tensura_tno.greatsage.ui.voice_language.en"),
            Map.entry("Français", "tensura_tno.greatsage.ui.voice_language.fr"),
            Map.entry("Español", "tensura_tno.greatsage.ui.voice_language.es"),
            Map.entry("Português (Brasil)", "tensura_tno.greatsage.ui.voice_language.pt"),
            Map.entry("Türkçe", "tensura_tno.greatsage.ui.voice_language.tr"),
            Map.entry("Tiếng Việt", "tensura_tno.greatsage.ui.voice_language.vi"),
            Map.entry("한국어", "tensura_tno.greatsage.ui.voice_language.ko"),
            Map.entry("中文（普通话）", "tensura_tno.greatsage.ui.voice_language.zh"),
            Map.entry("off", "tensura_tno.greatsage.ui.voice_input.off"),
            Map.entry("wake", "tensura_tno.greatsage.ui.voice_input.wake"),
            Map.entry("pushToTalk", "tensura_tno.greatsage.ui.voice_input.push_to_talk"),
            Map.entry("Default", "tensura_tno.greatsage.ui.alignment.default"),
            Map.entry("Majin", "tensura_tno.greatsage.ui.alignment.majin"),
            Map.entry("Holy", "tensura_tno.greatsage.ui.alignment.holy"),
            Map.entry("Chaos", "tensura_tno.greatsage.ui.alignment.chaos"),
            Map.entry("音声認識", "tensura_tno.greatsage.ui.voice_recognition"),
            Map.entry("新情報", "tensura_tno.greatsage.ui.whats_new")
    );

    private GreatSageUiLocalization() {
    }

    public static String localize(String original) {
        if (original == null) return null;
        String key = TRANSLATION_KEYS.get(original);
        return key == null ? original : Component.translatableWithFallback(key, fallback(original)).getString();
    }

    public static MutableComponent component(String original) {
        MutableComponent translated = createComponent(original);
        return translated == null ? Component.literal(original) : translated;
    }

    public static MutableComponent createComponent(String original) {
        if (original == null) return null;
        String key = TRANSLATION_KEYS.get(original);
        return key == null ? null : Component.translatableWithFallback(key, fallback(original));
    }

    private static String fallback(String original) {
        return switch (original) {
            case "音声認識" -> "Speech Recognition";
            case "新情報" -> "What's New";
            default -> original;
        };
    }
}
