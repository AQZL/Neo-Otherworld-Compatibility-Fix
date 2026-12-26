package com.tensura_tno.compat.greatsage;

import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.BooleanSupplier;

public final class GreatSageBirthSettlement {
    private static final ThreadLocal<Submission> ACTIVE = new ThreadLocal<>();

    private GreatSageBirthSettlement() {}

    public static boolean submit(Player player, ReincarnationMenu menu, BooleanSupplier submission) {
        Submission previous = ACTIVE.get();
        for (Submission enclosing = previous; enclosing != null; enclosing = enclosing.previous) {
            if (enclosing.player == player && enclosing.menu == menu) return submission.getAsBoolean();
        }
        Submission current = new Submission(player, menu, previous);
        ACTIVE.set(current);
        boolean accepted;
        try {
            accepted = submission.getAsBoolean();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }

        if (accepted && current.settlement != null) current.settlement.run();
        return accepted;
    }

    public static boolean defer(Player player, AbstractContainerMenu menu, Runnable settlement) {
        for (Submission current = ACTIVE.get(); current != null; current = current.previous) {
            if (current.player == player && current.menu == menu) {
                if (current.settlement == null) current.settlement = settlement;
                return true;
            }
        }
        return false;
    }

    private static final class Submission {
        private final Player player;
        private final ReincarnationMenu menu;
        private final Submission previous;
        private Runnable settlement;

        private Submission(Player player, ReincarnationMenu menu, Submission previous) {
            this.player = player;
            this.menu = menu;
            this.previous = previous;
        }
    }
}
