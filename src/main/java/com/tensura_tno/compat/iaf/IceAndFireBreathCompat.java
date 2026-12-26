package com.tensura_tno.compat.iaf;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class IceAndFireBreathCompat {
    private static final String FORGE_CLASS = "com.iafenvoy.iceandfire.item.block.entity.DragonForgeInputBlockEntity";
    private static final Map<Class<?>, Method> FORGE_METHODS = new ConcurrentHashMap<>();

    private IceAndFireBreathCompat() {}

    public static Block block(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("iceandfire", path))
                .orElse(null);
    }

    public static boolean isBlock(BlockState state, String path) {
        Block block = block(path);
        return block != null && state.is(block);
    }

    public static boolean isForgeInput(BlockEntity entity) {
        if (entity == null) return false;
        for (Class<?> type = entity.getClass(); type != null; type = type.getSuperclass()) {
            if (FORGE_CLASS.equals(type.getName())) return true;
        }
        return false;
    }

    public static void chargeForge(Object entity) {
        Method method = FORGE_METHODS.computeIfAbsent(entity.getClass(), IceAndFireBreathCompat::findForgeMethod);
        try {
            if (method.getParameterCount() == 0) {
                method.invoke(entity);
            } else {
                method.invoke(entity, 1.0D);
            }
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to charge Ice and Fire dragon forge", exception);
        }
    }

    private static Method findForgeMethod(Class<?> type) {
        try {
            return type.getMethod("onHitWithFlame");
        } catch (NoSuchMethodException oldApiMissing) {
            try {
                return type.getMethod("onHitWithFlame", double.class);
            } catch (NoSuchMethodException newApiMissing) {
                throw new IllegalStateException("Unsupported Ice and Fire dragon forge API: " + type.getName(), newApiMissing);
            }
        }
    }
}
