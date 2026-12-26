package com.tensura_tno.client.ftb;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.config.StringConfig;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class SkillSelectionConfig extends ConfigValue<String> {
    private final Map<String, SkillResource> skills;

    SkillSelectionConfig(Collection<SkillResource> resources) {
        skills = new LinkedHashMap<>();
        resources.stream()
                .sorted(Comparator.comparing((SkillResource skill) -> skill.getName().getString(),
                        String.CASE_INSENSITIVE_ORDER).thenComparing(SkillResource::stack))
                .forEach(skill -> skills.put(skill.stack(), skill));
    }

    public static void replaceAbilityOption(ConfigGroup group) {
        StringConfig original = group.getValues().stream()
                .filter(value -> "ability".equals(value.id) && value instanceof StringConfig)
                .map(StringConfig.class::cast)
                .findFirst().orElse(null);
        if (original != null) {
            replace(group, original, new SkillSelectionConfig(snapshotSkills()));
        }
    }

    static void replace(ConfigGroup group, StringConfig original, SkillSelectionConfig selector) {
        group.add(original.id, selector, original.getValue(), selected -> {
            original.setValue(selected);
            original.applyValue();
        }, original.getDefaultValue()).setNameKey(original.getNameKey()).setCanEdit(original.getCanEdit());
    }

    private static List<SkillResource> snapshotSkills() {
        List<SkillResource> resources = new ArrayList<>();
        var registry = SkillAPI.getSkillRegistry();
        for (ManasSkill skill : registry) {
            ResourceLocation id = registry.getId(skill);
            if (id == null) continue;
            Component name = skill.getName();
            String displayName = name == null ? id.toString() : name.getString();
            ResourceLocation texture = skill.getSkillIcon();
            resources.add(new SkillResource(id.toString(), Component.literal(displayName),
                    texture == null ? Icons.INFO : Icon.getIcon(texture)));
        }
        return resources;
    }

    Collection<SkillResource> getSkills() {
        return List.copyOf(skills.values());
    }

    private SkillResource resource(String id) {
        SkillResource skill = skills.get(id);

        return skill != null ? skill : SkillResource.missing(id);
    }

    @Override
    public Component getStringForGUI(String value) {
        return resource(value).getName();
    }

    @Override
    public Icon getIcon(String value) {
        return resource(value).getIcon();
    }

    @Override
    public void onClicked(Widget clicked, MouseButton button, ConfigCallback callback) {
        if (getCanEdit()) {
            new SkillSelectionScreen(this, callback).openGui();
        }
    }

    boolean isEmpty() { return getResource().isEmpty(); }
    SkillResource getResource() { return resource(getValue()); }

    boolean setResource(SkillResource selected) {
        return selected != null && skills.containsKey(selected.stack()) && setCurrentValue(selected.stack());
    }
}
