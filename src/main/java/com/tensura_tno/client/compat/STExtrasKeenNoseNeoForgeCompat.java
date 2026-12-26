package com.tensura_tno.client.compat;

import io.github.manasmods.tensura.ability.SkillClientUtils;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

public final class STExtrasKeenNoseNeoForgeCompat {
    private static final ResourceLocation EARTH_SENSE = ResourceLocation.fromNamespaceAndPath(
            "stextras", "earth_sense");
    private static boolean registered;

    public static synchronized void registerIfNeeded() {
        if (registered || hasNativeXrayRegistration()) {
            registered = true;
            return;
        }

        addOutline(0x404040, "minecraft:coal_ore", "minecraft:deepslate_coal_ore");
        addOutline(0xD9D9D9, "minecraft:iron_ore", "minecraft:deepslate_iron_ore");
        addOutline(0xFF8C33, "minecraft:copper_ore", "minecraft:deepslate_copper_ore");
        addOutline(0xFFD940,
                "minecraft:gold_ore", "minecraft:deepslate_gold_ore", "minecraft:nether_gold_ore");
        addOutline(0xFF4040, "minecraft:redstone_ore", "minecraft:deepslate_redstone_ore");
        addOutline(0x33F266, "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore");
        addOutline(0x4073FF,
                "minecraft:lapis_ore", "minecraft:deepslate_lapis_ore", "iceandfire:sapphire_ore");
        addOutline(0x26F2F2, "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore");
        addOutline(0xFFFFFF,
                "minecraft:nether_quartz_ore", "tensura:silver_ore", "tensura:deepslate_silver_ore");
        addOutline(0xB37340, "minecraft:ancient_debris");
        addOutline(0xFF66CC, "tensura:magic_ore", "tensura:deepslate_magic_ore");
        registered = true;
    }

    private static void addOutline(int rgb, String... blockIds) {
        Set<ResourceLocation> ids = new HashSet<>();
        Arrays.stream(blockIds)
                .map(ResourceLocation::tryParse)
                .filter(id -> id != null)
                .forEach(ids::add);
        Set<ResourceLocation> immutableIds = Set.copyOf(ids);

        float red = color(rgb, 16);
        float green = color(rgb, 8);
        float blue = color(rgb, 0);
        SkillClientUtils.XRAY_TYPES.add(player -> {
            MobEffectInstance effect = earthSense(player);
            if (effect == null) {
                return null;
            }
            int radius = Math.max(1, Math.min(64,
                    (int) Math.ceil(25.0D * (1.0D + Math.max(0, effect.getAmplifier()) * 0.2D))));
            return new SkillClientUtils.XrayType(
                    state -> immutableIds.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock())),
                    radius,
                    red,
                    green,
                    blue,
                    1.0F);
        });
    }

    private static MobEffectInstance earthSense(Player player) {
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(EARTH_SENSE);
        return effect == null ? null : player.getEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect));
    }

    private static boolean hasNativeXrayRegistration() {
        try {
            Class<?> config = Class.forName(
                    "org.crypticdev.stextras.config.ability.skill.STExtrasExtraSkillConfig$KeenNose",
                    false,
                    STExtrasKeenNoseNeoForgeCompat.class.getClassLoader());
            config.getField("block_outlines");
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    private static float color(int rgb, int shift) {
        return (float) ((rgb >> shift) & 0xFF) / 255.0F;
    }

    private STExtrasKeenNoseNeoForgeCompat() {}
}
