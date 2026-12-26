package com.tensura_tno.client.race;

import com.tensura_tno.network.ContractLittleFoxPackets;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.world.entity.player.Player;

final class FoxCompanionView {
    private FoxCompanionView() {}

    static boolean isDeployed(Player player) {
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        return race != null && race.getTag() != null && race.getTag().getBoolean(ContractLittleFoxPackets.DEPLOYED);
    }
}
