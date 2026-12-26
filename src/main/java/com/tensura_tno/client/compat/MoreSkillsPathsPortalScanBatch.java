package com.tensura_tno.client.compat;

import java.util.BitSet;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;

public final class MoreSkillsPathsPortalScanBatch {
    private MoreSkillsPathsPortalScanBatch() {
    }

    public static Iterable<BlockPos> iterable(
            BlockPos anchor,
            int[] columnX,
            int[] columnZ,
            int verticalDiameter,
            int verticalRadius,
            int start,
            int end
    ) {
        return iterable(anchor, columnX, columnZ, verticalDiameter, verticalRadius, start, end, null);
    }

    public static Iterable<BlockPos> iterable(
            BlockPos anchor,
            int[] columnX,
            int[] columnZ,
            int verticalDiameter,
            int verticalRadius,
            int start,
            int end,
            IntConsumer onPositionVisited
    ) {
        return iterable(anchor, columnX, columnZ, verticalDiameter, verticalRadius, start, end,
                null, end - start, onPositionVisited);
    }

    static Iterable<BlockPos> iterable(
            BlockPos anchor, int[] columnX, int[] columnZ, int verticalDiameter, int verticalRadius,
            int start, int end, BitSet candidates, int budget, IntConsumer onPositionVisited
    ) {
        return () -> new BatchIterator(
                anchor,
                columnX,
                columnZ,
                verticalDiameter,
                verticalRadius,
                start,
                end,
                candidates,
                budget,
                onPositionVisited
        );
    }

    private static final class BatchIterator implements Iterator<BlockPos> {
        private final BlockPos anchor;
        private final int[] columnX;
        private final int[] columnZ;
        private final int verticalDiameter;
        private final int verticalRadius;
        private final int end;
        private final BitSet candidates;
        private int remaining;
        private final IntConsumer onPositionVisited;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private int index;

        private BatchIterator(
                BlockPos anchor,
                int[] columnX,
                int[] columnZ,
                int verticalDiameter,
                int verticalRadius,
                int start,
                int end,
                BitSet candidates,
                int budget,
                IntConsumer onPositionVisited
        ) {
            this.anchor = anchor;
            this.columnX = columnX;
            this.columnZ = columnZ;
            this.verticalDiameter = verticalDiameter;
            this.verticalRadius = verticalRadius;
            this.index = start;
            this.end = end;
            this.candidates = candidates;
            this.remaining = budget;
            this.onPositionVisited = onPositionVisited;
        }

        @Override
        public boolean hasNext() {
            return index < end && remaining > 0;
        }

        @Override
        public BlockPos next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            int positionIndex = index;
            remaining--;
            if (candidates == null) {
                index++;
            } else {
                int next = candidates.nextSetBit(index + 1);
                index = next < 0 ? end : Math.min(next, end);
            }
            int columnIndex = positionIndex / verticalDiameter;
            int yOffset = positionIndex % verticalDiameter - verticalRadius;
            cursor.set(
                    anchor.getX() + columnX[columnIndex],
                    anchor.getY() + yOffset,
                    anchor.getZ() + columnZ[columnIndex]
            );
            if (onPositionVisited != null) {
                onPositionVisited.accept(index);
            }
            return cursor;
        }
    }
}
