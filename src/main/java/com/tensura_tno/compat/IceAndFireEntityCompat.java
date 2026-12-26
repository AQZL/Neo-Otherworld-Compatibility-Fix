package com.tensura_tno.compat;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.entity.PartEntity;

public final class IceAndFireEntityCompat {
    private static final ResourceLocation DRAGON_SKULL = iceAndFireId("dragon_skull");
    private static final Set<ResourceLocation> DRAGON_TYPES = Set.of(
            iceAndFireId("fire_dragon"),
            iceAndFireId("ice_dragon"),
            iceAndFireId("lightning_dragon"));
    private static final ClassValue<Optional<Method>> DEAD_STATE_METHOD = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            for (String methodName : new String[] {"isModelDead", "isMobDead"}) {
                try {
                    Method method = type.getMethod(methodName);
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class || returnType == Boolean.class) {
                        return Optional.of(method);
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                }
            }
            return Optional.empty();
        }
    };
    private static final ClassValue<Optional<Method>> DEATH_STAGE_METHOD = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            try {
                Method method = type.getMethod("getDeathStage");
                return method.getReturnType() == int.class ? Optional.of(method) : Optional.empty();
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return Optional.empty();
            }
        }
    };

    private IceAndFireEntityCompat() {
    }

    public static boolean isDragonRemains(Entity entity) {
        return isDragonRemains(entity, true);
    }

    public static boolean isConfirmedDragonRemains(Entity entity) {
        return isDragonRemains(entity, false);
    }

    private static boolean isDragonRemains(Entity entity, boolean unreadableState) {
        if (entity instanceof PartEntity<?> part) {
            entity = part.getParent();
        }
        if (entity == null) {
            return false;
        }
        ResourceLocation entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        Entity dragon = entity;
        return isDragonRemains(entityTypeId, () -> readModelDead(dragon, unreadableState), unreadableState);
    }

    public static boolean isTensuraCombatEntity(Entity entity) {
        return entity != null
                && isTensuraCombatEntity(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    static boolean isTensuraCombatEntity(ResourceLocation entityTypeId) {
        return entityTypeId != null && ("tensura".equals(entityTypeId.getNamespace())
                || "tensura_neb".equals(entityTypeId.getNamespace()));
    }

    public static boolean shouldIgnoreDragonRemains(Entity attacker, Entity target) {
        return isTensuraCombatEntity(attacker) && isDragonRemains(target);
    }

    public static boolean shouldBlockDragonRemainsDamage(DamageSource source, Entity target) {
        Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        return shouldIgnoreDragonRemains(attacker, target);
    }

    static boolean isDragonRemains(ResourceLocation entityTypeId, BooleanSupplier modelDeadState) {
        return isDragonRemains(entityTypeId, modelDeadState, true);
    }

    static boolean isConfirmedDragonRemains(ResourceLocation entityTypeId, BooleanSupplier modelDeadState) {
        return isDragonRemains(entityTypeId, modelDeadState, false);
    }

    private static boolean isDragonRemains(ResourceLocation entityTypeId, BooleanSupplier modelDeadState,
            boolean unreadableState) {
        if (DRAGON_SKULL.equals(entityTypeId)) {
            return true;
        }
        if (entityTypeId == null || !DRAGON_TYPES.contains(entityTypeId)) {
            return false;
        }
        try {
            return modelDeadState.getAsBoolean();
        } catch (RuntimeException ignored) {
            return unreadableState;
        }
    }

    private static boolean readModelDead(Entity entity, boolean unreadableState) {
        return readDragonRemainsState(entity, unreadableState);
    }

    static boolean readDragonRemainsState(Object entity, boolean unreadableState) {
        boolean modelDead = unreadableState;
        Optional<Method> method = DEAD_STATE_METHOD.get(entity.getClass());
        if (method.isPresent()) {
            try {
                Object result = method.get().invoke(entity);
                modelDead = result instanceof Boolean dead ? dead : unreadableState;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        if (modelDead) {
            return true;
        }
        Optional<Method> stage = DEATH_STAGE_METHOD.get(entity.getClass());
        if (stage.isPresent()) {
            try {
                return ((Integer) stage.get().invoke(entity)) > 0;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return false;
    }

    private static ResourceLocation iceAndFireId(String path) {
        return ResourceLocation.fromNamespaceAndPath("iceandfire", path);
    }
}
