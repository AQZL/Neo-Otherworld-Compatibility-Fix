package com.tensura_tno.client.compat;

import java.lang.ref.WeakReference;
import java.util.BitSet;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

public final class MoreSkillsPathsPortalScanScheduler {
    public static final int HORIZONTAL_RADIUS = 32;
    public static final int VERTICAL_RADIUS = 16;
    public static final int TOTAL_POSITIONS = 65 * 65 * 33;
    public static final int POSITIONS_PER_TICK = 4096;
    public static final int RESCAN_INTERVAL_TICKS = 10;

    private static final int VERTICAL_DIAMETER = VERTICAL_RADIUS * 2 + 1;
    private static final int COLUMN_COUNT = (HORIZONTAL_RADIUS * 2 + 1) * (HORIZONTAL_RADIUS * 2 + 1);
    private static final int[] COLUMN_X = new int[COLUMN_COUNT];
    private static final int[] COLUMN_Z = new int[COLUMN_COUNT];

    static {
        int column = 0;
        for (int radius = 0; radius <= HORIZONTAL_RADIUS; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == radius) {
                        COLUMN_X[column] = x;
                        COLUMN_Z[column] = z;
                        column++;
                    }
                }
            }
        }
    }

    private WeakReference<Object> level = new WeakReference<>(null);
    private BlockPos anchor;
    private BitSet candidates;
    private int index;
    private long lastBatchTick = Long.MIN_VALUE;
    private long rescanAtTick;

    public static boolean matchesSearchBox(BlockPos lower, BlockPos upper) {
        return (long) upper.getX() - lower.getX() == 2L * HORIZONTAL_RADIUS
                && (long) upper.getY() - lower.getY() == 2L * VERTICAL_RADIUS
                && (long) upper.getZ() - lower.getZ() == 2L * HORIZONTAL_RADIUS;
    }

    public Iterable<BlockPos> nextBatch(Object currentLevel, long gameTick, BlockPos center) {
        if (currentLevel == null) {
            reset();
            return List.of();
        }

        if (level.get() != currentLevel || anchor == null || gameTick < lastBatchTick) {
            restart(currentLevel, center);
        } else if (leftSearchBox(center)) {
            long previousBatchTick = lastBatchTick;
            restart(currentLevel, center);

            lastBatchTick = previousBatchTick;
        }
        if (lastBatchTick == gameTick) {
            return List.of();
        }
        if (index >= TOTAL_POSITIONS) {
            if (gameTick < rescanAtTick) {
                return List.of();
            }
            restart(currentLevel, center);
        }

        lastBatchTick = gameTick;
        if (index == 0 && candidates == null && currentLevel instanceof ClientLevel clientLevel) {
            candidates = MoreSkillsPathsPortalSections.findCandidates(clientLevel, anchor, COLUMN_X, COLUMN_Z);
            if (candidates != null) {
                index = candidates.nextSetBit(0);
                if (index < 0) {
                    index = TOTAL_POSITIONS;
                    rescanAtTick = gameTick + RESCAN_INTERVAL_TICKS;
                    return List.of();
                }
            }
        }
        return MoreSkillsPathsPortalScanBatch.iterable(
                anchor, COLUMN_X, COLUMN_Z, VERTICAL_DIAMETER, VERTICAL_RADIUS, index, TOTAL_POSITIONS,
                candidates, POSITIONS_PER_TICK,
                nextIndex -> {
                    index = nextIndex;
                    if (index == TOTAL_POSITIONS) {
                        rescanAtTick = gameTick + RESCAN_INTERVAL_TICKS;
                    }
                }
        );
    }

    private boolean leftSearchBox(BlockPos center) {
        return Math.abs((long) center.getX() - anchor.getX()) > HORIZONTAL_RADIUS
                || Math.abs((long) center.getY() - anchor.getY()) > VERTICAL_RADIUS
                || Math.abs((long) center.getZ() - anchor.getZ()) > HORIZONTAL_RADIUS;
    }

    private void restart(Object currentLevel, BlockPos center) {
        level = new WeakReference<>(currentLevel);
        anchor = center.immutable();
        candidates = null;
        index = 0;
        lastBatchTick = Long.MIN_VALUE;
        rescanAtTick = 0;
    }

    public void reset() {
        level.clear();
        anchor = null;
        candidates = null;
        index = 0;
        lastBatchTick = Long.MIN_VALUE;
        rescanAtTick = 0;
    }
}
