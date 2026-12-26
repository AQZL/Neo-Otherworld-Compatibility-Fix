package com.tensura_tno.client.compat;

import com.tensura_tno.TensuraTNOMod;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class VanillaBackportDryFoliage {
    public static final String TARGET = "com.blackgear.vanillabackport.client.api.color.LeafColors";
    private static volatile VanillaBackportDryFoliage registered;
    private final ColorResolver resolver;
    private final Map<Predicate<Holder<Biome>>, Integer> overrides;

    private VanillaBackportDryFoliage(ColorResolver resolver, Map<Predicate<Holder<Biome>>, Integer> overrides) {
        this.resolver = resolver;
        this.overrides = overrides;
    }

    @SubscribeEvent
    public static void register(RegisterColorHandlersEvent.ColorResolvers event) {
        if (!ModList.get().isLoaded("vanillabackport")) return;
        try {
            var colors = bind(Class.forName(TARGET, false, VanillaBackportDryFoliage.class.getClassLoader()));
            event.register(colors.resolver);
            registered = colors;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            TensuraTNOMod.LOGGER.warn("Using VanillaBackport's original leaf tint lookup", error);
        }
    }

    @SuppressWarnings("unchecked")
    static VanillaBackportDryFoliage bind(Class<?> type) throws ReflectiveOperationException {
        Field rules = type.getDeclaredField("COLOR_MAP");
        if (!rules.trySetAccessible() || !(rules.get(null) instanceof Map<?, ?> map)
                || !(type.getField("DRY_FOLIAGE_COLOR_RESOLVER").get(null) instanceof ColorResolver resolver)) {
            throw new NoSuchFieldException(type.getName());
        }
        for (var entry : map.entrySet()) {
            if (!(entry.getKey() instanceof Predicate<?>) || !(entry.getValue() instanceof Integer)) {
                throw new IllegalArgumentException("Unknown dry foliage color rule");
            }
        }
        return new VanillaBackportDryFoliage(resolver, (Map<Predicate<Holder<Biome>>, Integer>) map);
    }

    public static VanillaBackportDryFoliage registered() {
        return registered;
    }

    public int color(BlockAndTintGetter level, BlockPos pos, Holder<Biome> biome) {
        for (var entry : overrides.entrySet()) {
            if (entry.getKey().test(biome)) return entry.getValue();
        }
        return level.getBlockTint(pos, resolver);
    }
}
