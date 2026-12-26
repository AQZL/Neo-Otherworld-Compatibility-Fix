package com.tensura_tno.compat.greatsage;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Function;

public final class GreatSageVoiceArguments {
    public static final String SKILL_PREFIX = "@tno-skill:";
    public static final String ITEM_PREFIX = "@tno-item:";

    private GreatSageVoiceArguments() {}

    public static boolean isMarked(@Nullable String argument) {
        return argument != null && argument.startsWith("@tno-");
    }

    @Nullable
    public static ResourceLocation skillId(@Nullable String argument) {
        return parseId(argument, SKILL_PREFIX);
    }

    @Nullable
    public static ResourceLocation itemId(@Nullable String argument) {
        return parseId(argument, ITEM_PREFIX);
    }

    @Nullable
    private static ResourceLocation parseId(@Nullable String argument, String prefix) {
        if (argument == null || !argument.startsWith(prefix)) return null;
        String id = argument.substring(prefix.length());
        int separator = id.indexOf(':');

        if (separator <= 0 || separator == id.length() - 1 || id.indexOf(':', separator + 1) >= 0) return null;
        return ResourceLocation.tryParse(id);
    }

    @Nullable
    public static <T> T findExact(Iterable<T> candidates, @Nullable ResourceLocation id,
                                  Function<T, ResourceLocation> registryId) {
        if (id == null) return null;
        for (T candidate : candidates) {
            if (id.equals(registryId.apply(candidate))) return candidate;
        }
        return null;
    }

    @Nullable
    public static Skill lookupSkill(@Nullable String argument) {
        ResourceLocation id = skillId(argument);
        if (id == null) return null;
        for (ManasSkill entry : SkillAPI.getSkillRegistry()) {
            if (entry instanceof Skill skill && id.equals(skill.getRegistryName())) return skill;
        }
        return null;
    }

    public static boolean matchesItem(ItemStack stack, @Nullable String argument) {
        ResourceLocation id = itemId(argument);
        return id != null && !stack.isEmpty() && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    @Nullable
    public static Component resolveLabel(@Nullable String argument) {
        if (skillId(argument) != null) {
            Skill skill = lookupSkill(argument);
            return skill == null ? null : skill.getName();
        }
        ResourceLocation itemId = itemId(argument);
        if (itemId != null && BuiltInRegistries.ITEM.containsKey(itemId)) {
            return BuiltInRegistries.ITEM.get(itemId).getDescription();
        }
        return null;
    }

    public static String labelArgument(Component label) {
        if (label.getContents() instanceof TranslatableContents contents
                && contents.getArgs().length == 0 && label.getSiblings().isEmpty()) {
            return "@" + contents.getKey();
        }
        return label.getString();
    }

    public static String replyArgument(String argument) {
        if (!isMarked(argument)) return argument;
        Component label = resolveLabel(argument);
        return label == null ? "?" : labelArgument(label);
    }
}
