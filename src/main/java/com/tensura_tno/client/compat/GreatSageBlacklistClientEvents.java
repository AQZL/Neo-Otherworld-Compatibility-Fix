package com.tensura_tno.client.compat;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.Set;

@EventBusSubscriber(modid = "tensura_tno", value = Dist.CLIENT)
public final class GreatSageBlacklistClientEvents {
    private GreatSageBlacklistClientEvents() { }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GreatSageBlockedSkills.replace(Set.of());
    }
}
