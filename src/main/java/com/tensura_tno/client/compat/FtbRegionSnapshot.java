package com.tensura_tno.client.compat;

import java.lang.ref.SoftReference;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;

public final class FtbRegionSnapshot {
    private static final int PIXELS = 512 * 512;
    private static final int CAPACITY = 4;
    private static final ArrayBlockingQueue<SoftReference<FtbRegionSnapshot>> FREE = new ArrayBlockingQueue<>(CAPACITY);
    private static int prepared;
    private final short[][] heights = new short[2][PIXELS];
    private final int[][] colors = new int[3][PIXELS];
    private int shortCount;
    private int intCount;

    public static synchronized void prepareOne() {
        if (prepared < CAPACITY && FREE.remainingCapacity() > 0) {
            prepared++;
            FREE.offer(new SoftReference<>(new FtbRegionSnapshot()));
        }
    }

    public static FtbRegionSnapshot borrow() {
        SoftReference<FtbRegionSnapshot> ref;
        while ((ref = FREE.poll()) != null) {
            FtbRegionSnapshot snapshot = ref.get();
            if (snapshot != null) return snapshot;
        }
        return new FtbRegionSnapshot();
    }

    public short[] copy(short[] source, int length) {
        if (length != PIXELS || source.length != length || shortCount == heights.length) {
            return Arrays.copyOf(source, length);
        }
        int slot = shortCount++;
        System.arraycopy(source, 0, heights[slot], 0, length);
        return heights[slot];
    }

    public int[] copy(int[] source, int length) {
        if (length != PIXELS || source.length != length || intCount == colors.length) {
            return Arrays.copyOf(source, length);
        }
        int slot = intCount++;
        System.arraycopy(source, 0, colors[slot], 0, length);
        return colors[slot];
    }

    public Runnable releaseAfter(Runnable writer) {
        var pending = new AtomicReference<>(writer);
        return () -> {
            Runnable task = pending.getAndSet(null);
            if (task == null) return;
            try {
                task.run();
            } finally {
                shortCount = intCount = 0;
                FREE.offer(new SoftReference<>(this));
            }
        };
    }
}
