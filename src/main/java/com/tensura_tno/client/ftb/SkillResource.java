package com.tensura_tno.client.ftb;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.SearchTerms;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

record SkillResource(String stack, Component name, Icon icon) {
    static final SkillResource EMPTY = new SkillResource("", Component.empty(), Icon.empty());

    static SkillResource missing(String id) {
        return id == null || id.isEmpty() ? EMPTY : new SkillResource(id, Component.literal(id), Icons.INFO);
    }

    boolean matches(SearchTerms terms) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ResourceLocation.tryParse(stack);
        return id != null && terms.match(id, name.getString() + " " + stack, tag -> false);
    }

    boolean isEmpty() { return stack.isEmpty(); }
    Component getName() { return name; }
    Icon getIcon() { return icon; }
}
