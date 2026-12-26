package com.tensura_tno.client.race;

import com.tensura_tno.race.DaemonForm;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

public final class ArchDaemonLayer extends PlayerAccessoryLayer<DaemonPlayer> {
    public ArchDaemonLayer(PlayerRenderer parent) {
        super(parent, "player_arch_daemon");
    }

    @Override
    DaemonPlayer forPlayer(AbstractClientPlayer player) {
        return DaemonForm.of(player) == DaemonForm.ARCH ? DaemonPlayer.get(player, DaemonForm.ARCH) : null;
    }
}
