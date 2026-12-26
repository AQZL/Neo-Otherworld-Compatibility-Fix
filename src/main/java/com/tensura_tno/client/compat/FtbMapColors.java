package com.tensura_tno.client.compat;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import java.util.Arrays;

public final class FtbMapColors {
    private static final ThreadLocal<FtbMapColors> LOCAL = ThreadLocal.withInitial(FtbMapColors::new);
    private final int[][][] planes = new int[3][][];
    private final Color4I[] colors = new Color4I[4096];
    private final int[] colorKeys = new int[colors.length];
    private final long[] tintKeys = new long[1024];
    private final Color4I[] tints = new Color4I[tintKeys.length];
    private int depth;
    private int nextPlane;

    public static FtbMapColors current() {
        return LOCAL.get();
    }

    public void beginRender() {
        if (++depth == 1) nextPlane = 0;
    }

    public void endRender() {
        depth--;
    }

    public static int[][] newPlane(int width, int height) {
        int[][] plane = current().takePlane(width, height);
        return plane == null ? new int[width][height] : plane;
    }

    public int[][] takePlane(int width, int height) {
        if (depth != 1 || nextPlane >= planes.length || width != height || width < 512 || width > 526) {
            return null;
        }
        int slot = nextPlane++;
        int[][] plane = planes[slot];
        if (plane == null || plane.length != width) {
            return planes[slot] = new int[width][height];
        }

        for (int[] row : plane) Arrays.fill(row, 0);
        return plane;
    }

    public Color4I rgb(int red, int green, int blue) {
        int key = 0xFF000000 | (red & 255) << 16 | (green & 255) << 8 | (blue & 255);
        return color(key);
    }

    public static Color4I withAlpha(Color4I source, int alpha) {
        if (source.getClass() != Color4I.class || alpha <= 0 || alpha > 255
                || source == Color4I.BLACK || source == Color4I.WHITE) {
            return source.withAlpha(alpha);
        }
        return source.alphai() == alpha ? source : current().color(alpha << 24 | source.rgb());
    }

    private Color4I color(int key) {
        int slot = (key * 0x9E3779B9) >>> 20;

        if (colorKeys[slot] == key) return colors[slot];
        colorKeys[slot] = key;
        return colors[slot] = Color4I.rgba(key);
    }

    public Color4I withTint(Color4I base, Color4I tint) {
        if (base.getClass() != Color4I.class || tint.getClass() != Color4I.class) {
            return base.withTint(tint);
        }
        int a = base.rgba();
        int b = tint.rgba();
        long key = (long) a << 32 | (b & 0xFFFFFFFFL);
        int slot = ((31 * a + b) * 0x9E3779B9) >>> 22;
        if (tints[slot] != null && tintKeys[slot] == key) return tints[slot];
        Color4I value = base.withTint(tint);
        tintKeys[slot] = key;
        return tints[slot] = value;
    }
}
