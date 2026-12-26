package com.tensura_tno.compat.greatsage;

import dev.dedek.greatsage.GreatSageGameRules;
import net.minecraft.server.level.ServerPlayer;

public final class GreatSageServerAccess {
    private GreatSageServerAccess() { }

    public static boolean allowed(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && GreatSageGameRules.tools(player) && GreatSageGameRules.access(player);
    }
}
