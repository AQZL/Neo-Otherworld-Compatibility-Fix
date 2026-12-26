package com.tensura_tno.ability.skill;

import com.tensura_tno.ability.skill.SpiritSummonSkill.SpiritSummonPockets;
import com.tensura_tno.world.TensuraTNOGameRules;
import com.tensura_tno.TensuraTNOMod;
import java.lang.reflect.Field;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class SpiritSummonLimits {
    private static final String VANILLA_NAMESPACE = "minecraft";
    private static final TagKey<EntityType<?>> BLACKLIST = entityTag(TensuraTNOMod.MOD_ID, "spirit_summon_blacklist");
    private static final TagKey<EntityType<?>> BOSS_ALLOWLIST = entityTag(TensuraTNOMod.MOD_ID, "spirit_summon_boss_allowlist");
    private static final java.util.List<TagKey<EntityType<?>>> BOSS_TAGS = java.util.List.of(
            entityTag("c", "bosses"), entityTag("forge", "bosses"), entityTag("minecraft", "bosses"),
            entityTag(TensuraTNOMod.MOD_ID, "spirit_summon_bosses"));

    private static final ClassValue<Boolean> BOSS_CLASS = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            for (Class<?> current = type; current != null && current != Entity.class; current = current.getSuperclass()) {
                if (current.getSimpleName().toLowerCase(java.util.Locale.ROOT).contains("boss")) return true;
                try {
                    for (Field field : current.getDeclaredFields()) {
                        if (BossEvent.class.isAssignableFrom(field.getType())) return true;
                    }
                } catch (LinkageError | SecurityException error) {
                    return true;
                }
            }
            return false;
        }
    };

    private static TagKey<EntityType<?>> entityTag(String namespace, String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(namespace, name));
    }

    public static boolean isBossAllowed(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        if (type.is(BLACKLIST)) return false;
        if (type.is(BOSS_ALLOWLIST)) return true;
        return BOSS_TAGS.stream().noneMatch(type::is) && !BOSS_CLASS.get(entity.getClass());
    }

    public static double normalMaxHealth(LivingEntity entity) {
        return SpiritSummonHealth.normalMaxHealth(entity.getAttribute(Attributes.MAX_HEALTH));
    }

    private SpiritSummonLimits() {}

    public static boolean isVanillaOnlyEnforced(Level level) {
        return level.getGameRules().getBoolean(TensuraTNOGameRules.SPIRIT_SUMMON_VANILLA_ONLY);
    }

    public static int getMaxHealthLimit(Level level) {
        return level.getGameRules().getInt(TensuraTNOGameRules.SPIRIT_SUMMON_MAX_HEALTH);
    }

    public static boolean isVanilla(ResourceLocation entityId) {
        return entityId != null && VANILLA_NAMESPACE.equals(entityId.getNamespace());
    }

    public static boolean isMaxHealthAllowed(Level level, LivingEntity entity) {
        AttributeInstance attr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) return false;
        return attr.getBaseValue() <= getMaxHealthLimit(level);
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Level level = player.level();
        GameRules rules = level.getGameRules();
        boolean enforceVanilla = rules.getBoolean(TensuraTNOGameRules.SPIRIT_SUMMON_VANILLA_ONLY);
        int maxHpLimit = rules.getInt(TensuraTNOGameRules.SPIRIT_SUMMON_MAX_HEALTH);

        var entries = new java.util.ArrayList<>(SpiritSummonPockets.getAbsorbedEntities(player));
        for (String entityId : entries) {
            if (!isEntryAllowed(level, entityId, enforceVanilla, maxHpLimit)) {
                SpiritSummonPockets.removeAbsorbedEntity(player, entityId);
            }
        }
    }

    private static boolean isEntryAllowed(Level level, String entityId, boolean enforceVanilla, int maxHpLimit) {
        ResourceLocation rl = ResourceLocation.tryParse(entityId);
        if (rl == null) return false;
        if (enforceVanilla && !isVanilla(rl)) return false;

        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) return false;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);

        Entity probe = type.create(level);
        try {
            if (!(probe instanceof LivingEntity living)) return false;
            AttributeInstance attr = living.getAttribute(Attributes.MAX_HEALTH);
            if (attr == null) return false;
            return attr.getBaseValue() <= maxHpLimit;
        } finally {
            if (probe != null) probe.discard();
        }
    }
}
