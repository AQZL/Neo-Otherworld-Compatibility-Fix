package com.tensura_tno.compat;

import com.tensura_tno.TensuraTNOMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class CookeryVitalityOffspring {
    private static final String ORIGIN = "tensura_tno:vitality_offspring";

    private CookeryVitalityOffspring() {}

    public static void mark(Entity entity) {
        entity.getPersistentData().putBoolean(ORIGIN, true);
    }

    public static boolean isMarked(Entity entity) {
        return entity.getPersistentData().getBoolean(ORIGIN);
    }

    public static void copyOrigin(Entity original, Entity replacement) {
        if (isMarked(original)) {
            mark(replacement);
        }
    }

    @SubscribeEvent
    public static void onConversion(LivingConversionEvent.Post event) {
        copyOrigin(event.getEntity(), event.getOutcome());
    }

    public static void saveToBucket(Entity entity, ItemStack bucket) {
        if (isMarked(entity)) {
            CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, data -> data.putBoolean(ORIGIN, true));
        }
    }

    public static void loadFromBucket(Entity entity, CompoundTag data) {
        if (data.getBoolean(ORIGIN)) {
            mark(entity);
        }
    }
}
