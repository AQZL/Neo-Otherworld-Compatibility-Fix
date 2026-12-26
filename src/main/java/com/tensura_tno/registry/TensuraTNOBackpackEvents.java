package com.tensura_tno.registry;

import com.tensura_tno.TensuraTNOMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class TensuraTNOBackpackEvents {
    private TensuraTNOBackpackEvents() {
    }

    @SubscribeEvent
    public static void registerBackpackBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(ModBlocks.BACKPACK_TILE_TYPE.get(),
                TensuraTNOBlocks.LOW_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.HIGH_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.PURE_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.ADAMANTITE_BACKPACK.get(),
                TensuraTNOBlocks.HIHIIROKANE_BACKPACK.get());
    }

    @SubscribeEvent
    public static void addToSophisticatedBackpacksTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTab().equals(ModItems.CREATIVE_TAB.get())) {
            return;
        }

        event.accept(TensuraTNOBackpacks.LOW_MAGISTEEL_BACKPACK.get());
        event.accept(TensuraTNOBackpacks.HIGH_MAGISTEEL_BACKPACK.get());
        event.accept(TensuraTNOBackpacks.PURE_MAGISTEEL_BACKPACK.get());
        event.accept(TensuraTNOBackpacks.ADAMANTITE_BACKPACK.get());
        event.accept(TensuraTNOBackpacks.HIHIIROKANE_BACKPACK.get());
    }
}
