package com.tensura_tno.client.race;

import com.tensura_tno.race.RaceModelFamily;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

public final class BeastfolkLayer extends PlayerAccessoryLayer<BeastfolkPlayer> {
    public BeastfolkLayer(PlayerRenderer parent) {
        super(parent, "player_beastfolk");
    }

    @Override
    BeastfolkPlayer forPlayer(AbstractClientPlayer player) {
        return matches(player, RaceModelFamily.BEASTFOLK) ? BeastfolkPlayer.get(player) : null;
    }
}
