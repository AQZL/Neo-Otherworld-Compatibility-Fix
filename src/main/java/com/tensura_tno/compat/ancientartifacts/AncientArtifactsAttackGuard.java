package com.tensura_tno.compat.ancientartifacts;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

public final class AncientArtifactsAttackGuard {
    public static final ResourceLocation ARMOR_EXPLOITATION_ID = ResourceLocation.fromNamespaceAndPath(
            "ancient_artifacts", "shadowbind_bracelet_armor_exploitation");
    private static final ResourceLocation CRITICAL_ATTACK_CHANCE = ResourceLocation.fromNamespaceAndPath(
            "manascore_attribute", "critical_attack_chance");
    private static final ThreadLocal<Set<AttributeInstance>> ACTIVE = ThreadLocal.withInitial(
            () -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private AncientArtifactsAttackGuard() { }

    public static void attack(Player player, Runnable attack) {
        if (!ModList.get().isLoaded("ancient_artifacts")) {
            attack.run();
            return;
        }
        AttributeInstance attribute = BuiltInRegistries.ATTRIBUTE.getHolder(CRITICAL_ATTACK_CHANCE)
                .map(player::getAttribute).orElse(null);
        runGuarded(attribute, attack);
    }

    public static void runGuarded(AttributeInstance attribute, Runnable attack) {
        if (attribute == null) {
            attack.run();
            return;
        }

        Set<AttributeInstance> active = ACTIVE.get();
        boolean nested = !active.add(attribute);

        AttributeModifier outerModifier = nested ? attribute.getModifier(ARMOR_EXPLOITATION_ID) : null;
        try {
            attribute.removeModifier(ARMOR_EXPLOITATION_ID);
            attack.run();
        } finally {
            try {
                attribute.removeModifier(ARMOR_EXPLOITATION_ID);
                if (outerModifier != null) {
                    attribute.addTransientModifier(outerModifier);
                }
            } finally {
                if (!nested) {
                    active.remove(attribute);
                    if (active.isEmpty()) {
                        ACTIVE.remove();
                    }
                }
            }
        }
    }
}
