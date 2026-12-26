package com.tensura_tno.compat;

import net.minecraft.world.entity.player.Player;

public final class FtbNbtEditGuard {
    private FtbNbtEditGuard() { }

    public static boolean mayEdit(Player player) {
        return player != null && player.hasPermissions(2);
    }
}
