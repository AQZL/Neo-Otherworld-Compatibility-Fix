package com.tensura_tno.client.compat;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.compat.greatsage.GreatSageCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GreatSageResourcePacks {
    private GreatSageResourcePacks() { }

    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        if (!GreatSageCompat.enabled() || event.getPackType() != PackType.CLIENT_RESOURCES) return;
        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "resourcepacks/greatsage_patches"),
                PackType.CLIENT_RESOURCES, Component.literal("TNO Great Sage compatibility patches"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
