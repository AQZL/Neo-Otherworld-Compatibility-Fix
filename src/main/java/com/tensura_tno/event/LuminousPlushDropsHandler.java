package com.tensura_tno.event;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.registry.TensuraTNOItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class LuminousPlushDropsHandler {
    private static final ResourceLocation LUMINOUS =
            ResourceLocation.fromNamespaceAndPath("tensura_neb", "luminous_valentine");

    private LuminousPlushDropsHandler() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        var entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
                || !LUMINOUS.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) return;

        if (entity.saveWithoutId(new CompoundTag()).getInt("Phase") < 2) return;
        ItemEntity drop = new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(TensuraTNOItems.LUMINOUS_PLUSH.get()));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
}
