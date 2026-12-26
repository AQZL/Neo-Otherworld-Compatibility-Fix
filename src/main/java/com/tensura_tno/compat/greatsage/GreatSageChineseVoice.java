package com.tensura_tno.compat.greatsage;

import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;

public final class GreatSageChineseVoice {
    private static final Map<String, List<String>> PHRASES = load();

    private GreatSageChineseVoice() { }

    public record Match(String command, String argument) { }

    public static Map<String, List<String>> phrases() { return PHRASES; }

    public static String normalize(String text) {
        if (text == null) return "";
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[\\p{Z}\\s\\p{P}]+", "");
    }

    public static boolean isWake(String heard, List<String> wakeWords) {
        String text = normalize(heard);
        return sortedWakeWords(wakeWords).stream().anyMatch(text::startsWith);
    }

    public static String stripWake(String heard, List<String> wakeWords) {
        String text = normalize(heard);
        List<String> words = sortedWakeWords(wakeWords);
        boolean removed;
        do {
            removed = false;
            for (String word : words) {
                if (text.startsWith(word)) {
                    text = text.substring(word.length());
                    removed = true;
                    break;
                }
            }
        } while (removed && !text.isEmpty());
        return text;
    }

    private static List<String> sortedWakeWords(List<String> wakeWords) {
        return wakeWords.stream().map(GreatSageChineseVoice::normalize).filter(s -> !s.isEmpty())
                .distinct().sorted(Comparator.comparingInt(String::length).reversed()).toList();
    }

    public static Match parse(String heard, List<String> wakeWords, BiFunction<String, String, String> resolver) {
        String text = stripWake(heard, wakeWords);
        if (text.isEmpty()) return null;
        for (var entry : PHRASES.entrySet()) {
            if (entry.getKey().equals("wake")) continue;
            for (String phrase : entry.getValue()) {
                if (!phrase.contains("{name}") && text.equals(normalize(phrase))) {
                    return new Match(entry.getKey(), "");
                }
            }
        }
        Match found = null;
        for (var entry : PHRASES.entrySet()) {
            for (String phrase : entry.getValue()) {
                int marker = phrase.indexOf("{name}");
                if (marker < 0) continue;
                String before = normalize(phrase.substring(0, marker));
                String after = normalize(phrase.substring(marker + 6));
                if (text.length() <= before.length() + after.length()
                        || !text.startsWith(before) || !text.endsWith(after)) continue;
                String name = text.substring(before.length(), text.length() - after.length());
                String argument = resolver.apply(entry.getKey(), name);
                if (argument == null || argument.isBlank()) continue;
                Match candidate = new Match(entry.getKey(), argument);
                if (found != null && !found.equals(candidate)) return null;
                found = candidate;
            }
        }
        return found;
    }

    public static double confidence(String json) {
        try {
            var result = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("result");
            if (result == null || result.isEmpty()) return 0;
            double total = 0;
            for (var word : result) {
                double confidence = word.getAsJsonObject().get("conf").getAsDouble();
                if (!Double.isFinite(confidence) || confidence < 0 || confidence > 1) return 0;
                total += confidence;
            }
            return total / result.size();
        } catch (RuntimeException malformed) {
            return 0;
        }
    }

    private static Map<String, List<String>> load() {
        String path = "/assets/tensura_tno/compat/greatsage/scene/voice/zh_cn.json";
        try (var stream = GreatSageChineseVoice.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing Mandarin voice phrases");
            var object = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, List<String>> phrases = new LinkedHashMap<>();
            object.entrySet().forEach(entry -> {
                List<String> values = new ArrayList<>();
                entry.getValue().getAsJsonArray().forEach(value -> values.add(value.getAsString()));
                phrases.put(entry.getKey(), List.copyOf(values));
            });
            return java.util.Collections.unmodifiableMap(phrases);
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot load Mandarin voice phrases", failure);
        }
    }
}
