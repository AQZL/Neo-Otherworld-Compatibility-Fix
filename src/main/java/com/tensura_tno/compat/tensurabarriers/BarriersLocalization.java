package com.tensura_tno.compat.tensurabarriers;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BarriersLocalization {
    private static final String RESOURCE =
            "/assets/tensura_tno/compat/tensurabarriers/index.json";
    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)}");
    private static final Map<String, Entry> EXACT = new HashMap<>();
    private static final List<Template> TEMPLATES = new ArrayList<>();

    static {
        try (var stream = BarriersLocalization.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IllegalStateException("Missing " + RESOURCE);
            List<Entry> entries = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8),
                    new TypeToken<List<Entry>>() {}.getType());
            for (Entry entry : entries) {
                if ("template".equals(entry.kind())) {
                    TEMPLATES.add(compile(entry));
                } else {
                    EXACT.putIfAbsent(entry.match(), entry);
                }
            }

            TEMPLATES.sort(Comparator.comparingInt(Template::literalLength).reversed());
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot load Tensura Barriers localization", exception);
        }
    }

    private BarriersLocalization() {}

    public static @Nullable MutableComponent createComponent(String text) {
        return createComponent(text, 0);
    }

    private static @Nullable MutableComponent createComponent(String text, int depth) {
        if (text == null || text.isEmpty() || depth > 8) return null;
        Entry exact = EXACT.get(text);
        if (exact != null) return exact.component();
        for (Template template : TEMPLATES) {
            if (!text.startsWith(template.prefix()) || !text.endsWith(template.suffix())) continue;
            Matcher matcher = template.pattern().matcher(text);
            if (!matcher.matches()) continue;
            Object[] arguments = new Object[template.argumentCount()];
            for (int index = 0; index < arguments.length; index++) {
                arguments[index] = matcher.group("arg" + index);
            }
            int[] localized = template.entry().localizedArgs();
            if (localized != null) {
                for (int index : localized) {
                    MutableComponent nested = createComponent((String) arguments[index], depth + 1);
                    if (nested != null) arguments[index] = nested;
                }
            }

            return template.entry().component(arguments);
        }
        return null;
    }

    private static Template compile(Entry entry) {
        Matcher placeholders = ARGUMENT.matcher(entry.match());
        StringBuilder regex = new StringBuilder("\\A");
        List<Integer> seen = new ArrayList<>();
        int cursor = 0;
        int literalLength = 0;
        String prefix = "";
        while (placeholders.find()) {
            String literal = entry.match().substring(cursor, placeholders.start());
            if (cursor == 0) prefix = literal;
            literalLength += literal.length();
            regex.append(Pattern.quote(literal));
            int index = Integer.parseInt(placeholders.group(1));
            if (seen.contains(index)) {
                regex.append("\\k<arg").append(index).append('>');
            } else {
                seen.add(index);
                regex.append("(?<arg").append(index).append(">.*?)");
            }
            cursor = placeholders.end();
        }
        String suffix = entry.match().substring(cursor);
        regex.append(Pattern.quote(suffix)).append("\\z");
        for (int index = 0; index < seen.size(); index++) {
            if (!seen.contains(index)) throw new IllegalArgumentException("Non-contiguous arguments: " + entry.key());
        }
        return new Template(entry, Pattern.compile(regex.toString(), Pattern.DOTALL),
                prefix, suffix, seen.size(), literalLength + suffix.length());
    }

    private record Entry(String key, String match, String fallback, String kind, int[] localizedArgs) {
        MutableComponent component(Object... arguments) {
            return Component.translatableWithFallback(key, fallback, arguments);
        }
    }

    private record Template(Entry entry, Pattern pattern, String prefix, String suffix,
                            int argumentCount, int literalLength) {}
}
