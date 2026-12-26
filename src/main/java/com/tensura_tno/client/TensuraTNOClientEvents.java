package com.tensura_tno.client;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.client.race.AntAccessoryLayer;
import com.tensura_tno.client.race.ArchDaemonLayer;
import com.tensura_tno.client.race.BeastfolkLayer;
import com.tensura_tno.client.race.BeeAccessoryLayer;
import com.tensura_tno.client.race.CentipedeAccessoryLayer;
import com.tensura_tno.client.race.FairyLayer;
import com.tensura_tno.client.race.MerfolkTailLayer;
import com.tensura_tno.client.race.RaceHeadLayer;
import com.tensura_tno.client.race.WightRenderer;
import com.tensura_tno.client.renderer.FoxSpiritRenderer;
import com.tensura_tno.client.renderer.RimuruPlushItemRenderer;
import com.tensura_tno.client.renderer.RimuruPlushRenderer;
import com.tensura_tno.client.renderer.RimuruPlushRenderTypes;
import com.tensura_tno.client.model.RimuruPlushItemModel;
import com.tensura_tno.block.LuminousPlushBlock;
import net.minecraft.world.level.block.Blocks;
import com.tensura_tno.registry.TensuraTNOBlockEntities;
import com.tensura_tno.registry.TensuraTNOBlocks;
import com.tensura_tno.registry.TensuraTNOEntities;
import com.tensura_tno.registry.TensuraTNOItems;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.util.Lazy;

import java.io.IOException;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TensuraTNOClientEvents {
    private TensuraTNOClientEvents() {}

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        WightRenderer.bake(event.getEntityModels());
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new MerfolkTailLayer(renderer));
                renderer.addLayer(new RaceHeadLayer(renderer));
                renderer.addLayer(new ArchDaemonLayer(renderer));
                renderer.addLayer(new FairyLayer(renderer));
                renderer.addLayer(new BeastfolkLayer(renderer));
                renderer.addLayer(new AntAccessoryLayer(renderer));
                renderer.addLayer(new BeeAccessoryLayer(renderer));
                renderer.addLayer(new CentipedeAccessoryLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        RimuruPlushRenderTypes.registerShaders(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TensuraTNOEntities.FOX_SPIRIT.get(), FoxSpiritRenderer::new);
        event.registerBlockEntityRenderer(TensuraTNOBlockEntities.RIMURU_PLUSH.get(), RimuruPlushRenderer::new);
        event.registerBlockEntityRenderer(TensuraTNOBlockEntities.LUMINOUS_PLUSH.get(),
                context -> new RimuruPlushRenderer(context, "luminous_plush", LuminousPlushBlock.MODEL_SCALE));
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerBlock(new RimuruPlushParticles(), TensuraTNOBlocks.RIMURU_PLUSH.get());
        event.registerBlock(new RimuruPlushParticles(Blocks.WHITE_WOOL, Blocks.BLACK_WOOL),
                TensuraTNOBlocks.LUMINOUS_PLUSH.get());
        event.registerItem(new IClientItemExtensions() {
            private final Lazy<BlockEntityWithoutLevelRenderer> renderer = Lazy.of(() -> new RimuruPlushItemRenderer(
                    new RimuruPlushItemModel("luminous_plush", "animation.luminous."),
                    0.5F, 11.044, 0.959, 14.044, 1.507));

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer.get();
            }
        }, TensuraTNOItems.LUMINOUS_PLUSH.get());
        event.registerItem(new IClientItemExtensions() {
            private final Lazy<BlockEntityWithoutLevelRenderer> renderer = Lazy.of(RimuruPlushItemRenderer::new);

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer.get();
            }
        }, TensuraTNOItems.RIMURU_PLUSH.get());
    }
}
