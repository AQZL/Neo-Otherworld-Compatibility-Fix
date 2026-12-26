package com.tensura_tno.compat.moreskills;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import it.unimi.dsi.fastutil.chars.Char2ObjectOpenHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MoreSkillsHardcodedLocalization {
    private static final String INDEX_RESOURCE =
            "/assets/tensura_tno/compat/moreskills/moreskills_hardcoded_index.json";
    private static final String MORE_SKILLS_PACKAGE = "com.github.wal_bos.moreskills.";
    private static final Map<String, String> EXACT = loadIndex();
    private static final Char2ObjectOpenHashMap<List<Map.Entry<String, String>>> BY_INITIAL = indexFragments();

    private MoreSkillsHardcodedLocalization() {
    }

    public static boolean hasCandidate(String text) {
        if (text == null || text.isEmpty()) return false;
        if (EXACT.containsKey(text)) return true;

        for (int offset = 0; offset < text.length(); offset++) {
            if (longestAt(text, offset) != null) return true;
        }
        return false;
    }

    private static Char2ObjectOpenHashMap<List<Map.Entry<String, String>>> indexFragments() {
        var buckets = new Char2ObjectOpenHashMap<List<Map.Entry<String, String>>>();
        EXACT.entrySet().stream()
                .filter(entry -> isSafeFragment(entry.getKey()))
                .sorted(Map.Entry.<String, String>comparingByKey(Comparator.comparingInt(String::length)).reversed())
                .forEachOrdered(entry -> buckets.computeIfAbsent(entry.getKey().charAt(0),
                        ignored -> new ArrayList<>()).add(entry));
        return buckets;
    }

    private static @Nullable Map.Entry<String, String> longestAt(String text, int offset) {
        var entries = BY_INITIAL.get(text.charAt(offset));
        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
                var entry = entries.get(i);
                if (text.startsWith(entry.getKey(), offset)) return entry;
            }
        }
        return null;
    }

    public static @Nullable String findExactKey(String text) {
        return EXACT.get(text);
    }

    public static boolean isCalledFromMoreSkills() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(frames ->
                frames.limit(16).anyMatch(frame -> frame.getClassName().startsWith(MORE_SKILLS_PACKAGE)));
    }

    public static @Nullable MutableComponent createComponent(String text) {
        String exactKey = EXACT.get(text);
        if (exactKey != null) {
            return Component.translatableWithFallback(exactKey, text);
        }

        List<Segment> segments = split(text);
        if (segments == null) return null;

        MutableComponent result = MutableComponent.create(PlainTextContents.EMPTY);
        for (Segment segment : segments) {
            if (segment.translationKey() == null) {
                result.append(MutableComponent.create(PlainTextContents.create(segment.text())));
            } else {
                result.append(Component.translatableWithFallback(segment.translationKey(), segment.text()));
            }
        }
        return result;
    }

    public static @Nullable List<Segment> split(String text) {
        if (text == null || text.isEmpty()) return null;

        List<Segment> result = new ArrayList<>();
        int cursor = 0;
        boolean matched = false;

        for (int bestStart = 0; bestStart < text.length();) {
            var best = longestAt(text, bestStart);
            if (best == null) {
                bestStart++;
                continue;
            }
            if (bestStart > cursor) {
                result.add(new Segment(text.substring(cursor, bestStart), null));
            }

            result.add(new Segment(best.getKey(), best.getValue()));
            cursor = bestStart + best.getKey().length();
            bestStart = cursor;
            matched = true;
        }

        if (!matched) return null;
        if (cursor < text.length()) {
            result.add(new Segment(text.substring(cursor), null));
        }
        return result;
    }

    private static boolean isSafeFragment(String text) {
        if (text.isEmpty()) return false;
        if (text.length() >= 12) return true;
        if (Character.isWhitespace(text.charAt(0)) || Character.isWhitespace(text.charAt(text.length() - 1))) {
            return true;
        }
        return text.contains("|") || text.endsWith(":") || text.endsWith(": ");
    }

    private static Map<String, String> loadIndex() {
        try (InputStream stream = MoreSkillsHardcodedLocalization.class.getResourceAsStream(INDEX_RESOURCE)) {
            if (stream == null) return Map.of();
            Type type = new TypeToken<LinkedHashMap<String, String>>() { }.getType();
            Map<String, String> result = new Gson().fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), type);
            return result == null ? Map.of() : Map.copyOf(result);
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    public record Segment(String text, @Nullable String translationKey) {
    }
}
