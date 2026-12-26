package com.tensura_tno;

import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class QuestNameCache {
    private static final String LANG_PREFIX = "@lang:";
    private static final Map<ResourceLocation, Entry> QUESTS = new HashMap<>();

    private QuestNameCache() {}

    public static void update(List<?> quests, boolean replace) {
        Map<ResourceLocation, Entry> previous = new HashMap<>(QUESTS);
        if (replace) QUESTS.clear();
        for (Object quest : quests) {
            if (quest == null) continue;
            try {
                ResourceLocation id = (ResourceLocation) quest.getClass().getField("id").get(quest);
                if (id == null) continue;
                Field nameField = quest.getClass().getField("name");
                Entry old = previous.get(id);
                String original = old != null && old.quest == quest
                        ? old.original : (String) nameField.get(quest);
                Entry entry = new Entry(quest, nameField, original);
                QUESTS.put(id, entry);
                nameField.set(quest, resolveName(id, original));
            } catch (ReflectiveOperationException ignored) {
            }
        }
    }

    public static void reapply() {
        QUESTS.forEach((id, entry) -> {
            try {
                entry.nameField.set(entry.quest, resolveName(id, entry.original));
            } catch (IllegalAccessException ignored) {
            }
        });
    }

    public static String resolveName(ResourceLocation id, String fallback) {
        Entry entry = id == null ? null : QUESTS.get(id);
        String original = entry == null ? fallback : entry.original;
        Language language = Language.getInstance();
        if (original != null && original.startsWith(LANG_PREFIX)) {
            return resolveLangExpression(language, original.substring(LANG_PREFIX.length()));
        }
        if (id != null) {
            String key = id.getNamespace() + ".quest.name." + id.getPath();
            if (language.has(key)) return language.getOrDefault(key);
        }
        return original;
    }

    public static String resolveLangExpression(Language language, String expression) {
        StringBuilder result = new StringBuilder();
        for (String part : expression.split("\\+")) {
            if (part.isEmpty()) continue;
            result.append(part.startsWith("#") ? part.substring(1) : language.getOrDefault(part));
        }
        return result.toString();
    }

    private record Entry(Object quest, Field nameField, String original) {}
}
