package com.tensura_tno.world.spawn;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class SpawnRespawnRelocator {
    private SpawnRespawnRelocator() {
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SpawnRelocator.onPlayerRespawn(event);
    }
}
