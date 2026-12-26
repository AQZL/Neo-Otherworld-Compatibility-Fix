package com.tensura_tno.client.localization;

import com.tensura_tno.compat.greatsage.GreatSageChineseVoice;
import dev.dedek.greatsage.client.voice.VoiceGrammar;
import dev.dedek.greatsage.voice.VoiceCommand;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.ability.subclass.ISpatialStorage;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GreatSageChineseVoiceBridge {
    private GreatSageChineseVoiceBridge() { }

    public static VoiceGrammar.Match parse(String heard, LocalPlayer player, List<String> wakes, List<String> species) {
        Map<String, Map<String, String>> pools = new HashMap<>();
        var parsed = GreatSageChineseVoice.parse(heard, wakes, (id, name) -> {
            VoiceCommand command = VoiceCommand.byId(id);
            if (command == null) return null;
            String slot = command.slot().name();
            Map<String, String> pool = pools.computeIfAbsent(slot, key -> names(key, player, species));
            return pool.get(GreatSageChineseVoice.normalize(name));
        });
        if (parsed == null) return null;
        VoiceCommand command = VoiceCommand.byId(parsed.command());
        return command == null ? null : new VoiceGrammar.Match(command, parsed.argument());
    }

    private static Map<String, String> names(String slot, LocalPlayer player, List<String> species) {
        Map<String, String> names = new LinkedHashMap<>();
        if (slot.equals("SKILL")) {
            for (ManasSkill entry : SkillAPI.getSkillRegistry()) {
                if (entry instanceof Skill skill && skill.getRegistryName() != null) {
                    add(names, skill.getName().getString(), "@tno-skill:" + skill.getRegistryName());
                }
            }
        } else if (slot.equals("SPECIES")) {
            for (String name : species) add(names, name, name);
        } else if (slot.equals("ITEM")) {
            for (var item : BuiltInRegistries.ITEM) addItem(names, item.getDefaultInstance());
            if (player != null) {
                for (ItemStack stack : player.getInventory().items) addItem(names, stack);
                for (var instance : SkillAPI.getSkillsFrom(player).getLearnedSkills()) {
                    if (instance.getMastery() >= 0 && instance.getSkill() instanceof ISpatialStorage holder) {
                        try {
                            var inventory = holder.getSpatialStorage(instance, player.registryAccess());
                            if (inventory != null) {
                                for (int i = 0; i < inventory.getContainerSize(); i++) addItem(names, inventory.getItem(i));
                            }
                        } catch (RuntimeException unavailable) {
                        }
                    }
                }
            }
        }
        return names;
    }

    private static void addItem(Map<String, String> names, ItemStack stack) {
        if (!stack.isEmpty()) add(names, stack.getHoverName().getString(),
                "@tno-item:" + BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static void add(Map<String, String> names, String label, String value) {
        String key = GreatSageChineseVoice.normalize(label);
        if (key.isEmpty()) return;
        String previous = names.putIfAbsent(key, value);

        if (previous != null && !previous.equals(value)) names.put(key, "");
    }
}
