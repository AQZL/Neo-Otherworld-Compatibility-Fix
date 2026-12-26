package com.tensura_tno.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class SophisticatedTransferGuard {
    private SophisticatedTransferGuard() { }

    public static boolean canUseMenu(AbstractContainerMenu menu, Player player) {
        return menu != null && player != null && player.containerMenu == menu
                && !player.isSpectator() && menu.stillValid(player);
    }
}
