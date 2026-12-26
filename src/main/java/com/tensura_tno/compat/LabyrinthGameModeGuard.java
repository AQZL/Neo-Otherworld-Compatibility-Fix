package com.tensura_tno.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.function.BooleanSupplier;

public final class LabyrinthGameModeGuard {
    private static final ResourceLocation LABYRINTH = ResourceLocation.fromNamespaceAndPath("tensura", "labyrinth");
    private static final String RETURN_MODE = "tensura_tno:labyrinth_return_mode";
    private static final ThreadLocal<ClaimAttempt> ENTERING = new ThreadLocal<>();

    private LabyrinthGameModeGuard() {}

    public static boolean enter(ServerPlayer player, GameType requested, BooleanSupplier change) {
        if (!isInLabyrinth(player) || requested != GameType.ADVENTURE
                || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
            return change.getAsBoolean();
        }

        ClaimAttempt previous = ENTERING.get();
        ClaimAttempt attempt = new ClaimAttempt(player);
        ENTERING.set(attempt);
        try {
            boolean changed = change.getAsBoolean();

            if (changed && attempt.requests == 1 && attempt.assignments == 1 && isInLabyrinth(player)
                    && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
                CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                persisted.putInt(RETURN_MODE, GameType.SURVIVAL.getId());
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
            }
            return changed;
        } finally {
            if (previous == null) ENTERING.remove();
            else ENTERING.set(previous);
        }
    }

    public static void onModeChange(ServerPlayer player) {
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(RETURN_MODE);
        ClaimAttempt attempt = ENTERING.get();
        if (attempt != null && attempt.player == player) attempt.requests++;
    }

    public static void onModeAssignment(ServerPlayer player) {
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(RETURN_MODE);
        ClaimAttempt attempt = ENTERING.get();
        if (attempt != null && attempt.player == player) attempt.assignments++;
    }

    public static void restoreOutsideLabyrinth(ServerPlayer player) {
        if (isInLabyrinth(player)) return;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        boolean owned = persisted.contains(RETURN_MODE, Tag.TAG_INT)
                && persisted.getInt(RETURN_MODE) == GameType.SURVIVAL.getId();

        persisted.remove(RETURN_MODE);
        if (owned && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            player.setGameMode(GameType.SURVIVAL);
        }
    }

    private static boolean isInLabyrinth(ServerPlayer player) {
        return LABYRINTH.equals(player.level().dimension().location());
    }

    private static final class ClaimAttempt {
        private final ServerPlayer player;
        private int requests;
        private int assignments;

        private ClaimAttempt(ServerPlayer player) {
            this.player = player;
        }
    }
}
