package com.tensura_tno.race.fox_spirit;

import dev.architectury.event.EventResult;
import io.github.manasmods.tensura.event.TensuraEntityEvents;
import io.github.manasmods.tensura.network.c2s.RequestNamingMenuPacket;

public final class SpiritSummonNamingHandler {
    private static boolean registered;

    private SpiritSummonNamingHandler() {
    }

    public static synchronized void register() {
        if (registered) return;
        TensuraEntityEvents.NAMING_EVENT.register((entity, namer, epGain, cost, namingType, name) -> {
            if (namer == null || !SpiritSummonEntityHelper.isSpiritSummonOf(entity, namer)) {
                return EventResult.pass();
            }

            epGain.set(0.0D);
            cost.set(0.0D);
            namingType.set(RequestNamingMenuPacket.NamingType.LOW);
            return EventResult.pass();
        });
        registered = true;
    }
}
