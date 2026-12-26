package com.tensura_tno.compat.toolswap;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;

public final class SwapClick {
    private static final ThreadLocal<SwapClick> CURRENT = new ThreadLocal<>();
    private final Player player;
    private final BlockPos pos;
    private final Action action;
    private boolean swapped;

    public SwapClick(Player player, BlockPos pos, Action action) {
        this.player = player;
        this.pos = pos;
        this.action = action;
    }

    public LeftClickBlock dispatch(Supplier<LeftClickBlock> event) {
        SwapClick previous = CURRENT.get();
        CURRENT.set(this);
        try {
            return event.get();
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    private boolean matches(Player player, BlockPos pos) {
        return this.player == player && this.pos.equals(pos);
    }

    public static boolean isFinishing(Player player, BlockPos pos) {
        SwapClick click = CURRENT.get();
        return click != null && click.matches(player, pos) && click.action != Action.START_DESTROY_BLOCK;
    }

    public static void didSwap(Player player, BlockPos pos) {
        SwapClick click = CURRENT.get();
        if (click != null && click.matches(player, pos) && click.action == Action.START_DESTROY_BLOCK) {
            click.swapped = true;
        }
    }

    public boolean swapped() {
        return swapped;
    }
}
