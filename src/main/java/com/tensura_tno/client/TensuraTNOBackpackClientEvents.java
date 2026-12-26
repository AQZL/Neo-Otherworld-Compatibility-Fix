package com.tensura_tno.client;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.registry.TensuraTNOBackpacks;
import com.tensura_tno.registry.TensuraTNOBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.util.Lazy;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackItemStackRenderer;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.sleeping.SleepingBagService;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.sleeping.SleepingUpgradeItem;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class TensuraTNOBackpackClientEvents {
    private TensuraTNOBackpackClientEvents() {
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private final Lazy<BlockEntityWithoutLevelRenderer> ister = Lazy.of(
                    () -> new BackpackItemStackRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
            );

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ister.get();
            }
        },
                TensuraTNOBackpacks.LOW_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.HIGH_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.PURE_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.ADAMANTITE_BACKPACK.get(),
                TensuraTNOBackpacks.HIHIIROKANE_BACKPACK.get());
    }

    public static int itemColor(ItemStack backpack, int layer) {
        if (!(backpack.getItem() instanceof BackpackItem)) return -1;
        return switch (layer) {
            case 0 -> BackpackItem.getMainColor(backpack);
            case 1 -> BackpackItem.getAccentColor(backpack);
            case 2 -> BackpackRenderInfo.getSleepingBagColor(backpack) | 0xFF000000;
            default -> -1;
        };
    }

    @SubscribeEvent
    public static void registerItemColorHandlers(RegisterColorHandlersEvent.Item event) {
        event.register(TensuraTNOBackpackClientEvents::itemColor,
                TensuraTNOBackpacks.LOW_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.HIGH_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.PURE_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBackpacks.ADAMANTITE_BACKPACK.get(),
                TensuraTNOBackpacks.HIHIIROKANE_BACKPACK.get());
    }

    @SubscribeEvent
    public static void registerBlockColorHandlers(RegisterColorHandlersEvent.Block event) {
        event.register((state, blockDisplayReader, pos, tintIndex) -> {
            if (tintIndex < 0 || tintIndex > 2 || pos == null || blockDisplayReader == null) {
                return -1;
            }
            var backpack = WorldHelper.getBlockEntity(blockDisplayReader, pos, BackpackBlockEntity.class);
            return switch (tintIndex) {
                case 0 -> backpack.map(BackpackBlockEntity::getMainColor).orElse(BackpackWrapper.DEFAULT_MAIN_COLOR);
                case 1 -> backpack.map(BackpackBlockEntity::getAccentColor).orElse(BackpackWrapper.DEFAULT_ACCENT_COLOR);
                case 2 -> backpack.map(be -> SleepingBagService.getRenderColor(be.getBackpackWrapper().getRenderInfo()))
                        .orElse(SleepingUpgradeItem.DEFAULT_COLOR);
                default -> -1;
            };
        },
                TensuraTNOBlocks.LOW_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.HIGH_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.PURE_MAGISTEEL_BACKPACK.get(),
                TensuraTNOBlocks.ADAMANTITE_BACKPACK.get(),
                TensuraTNOBlocks.HIHIIROKANE_BACKPACK.get());
    }
}
