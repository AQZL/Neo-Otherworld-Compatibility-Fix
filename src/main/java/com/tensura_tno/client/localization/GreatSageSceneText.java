package com.tensura_tno.client.localization;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.IntToDoubleFunction;

public final class GreatSageSceneText {
    public static final ResourceLocation MINCHO = ResourceLocation.fromNamespaceAndPath("greatsage", "mincho");
    public static final float PLAIN_TO_MINCHO = 9.0F / 24.0F;
    private GreatSageSceneText() { }

    public static boolean usesMincho(String text) {
        return text != null && text.codePoints().anyMatch(codePoint -> switch (Character.UnicodeScript.of(codePoint)) {
            case HAN, HIRAGANA, KATAKANA, HANGUL -> true;
            default -> false;
        });
    }

    public static Component glyph(int codePoint) {
        return Component.literal(Character.toString(codePoint)).withStyle(Style.EMPTY.withFont(MINCHO));
    }

    public static Layout layout(String text, float plainScale, float plainTracking, float maxWidth,
                                IntToDoubleFunction advance) {
        int[] codePoints = text.codePoints().toArray();
        float[] widths = new float[codePoints.length];
        float scale = plainScale * PLAIN_TO_MINCHO;
        float gap = plainTracking * plainScale;
        float total = Math.max(0, codePoints.length - 1) * gap;
        for (int i = 0; i < codePoints.length; i++) {
            widths[i] = (float) advance.applyAsDouble(codePoints[i]);
            total += widths[i] * scale;
        }
        float fit = total > 0 ? Math.min(1.0F, Math.max(0, maxWidth) / total) : 1;
        scale *= fit;
        gap *= fit;
        total *= fit;
        float[] centers = new float[codePoints.length];
        float x = -total / 2;
        for (int i = 0; i < codePoints.length; i++) {
            centers[i] = x + widths[i] * scale / 2;
            x += widths[i] * scale + gap;
        }
        return new Layout(codePoints, widths, centers, scale, total);
    }

    public static void draw(GuiGraphics graphics, String text, float cx, float cy, float plainScale,
                            int rgb, float alpha, float plainTracking, float maxWidth) {
        int opacity = Mth.clamp(Math.round(alpha * 255), 0, 255);
        if (opacity <= 3 || plainScale <= 0 || text.isEmpty()) return;
        var font = Minecraft.getInstance().font;
        Layout layout = layout(text, plainScale, plainTracking, maxWidth, cp -> font.width(glyph(cp)));
        if (layout.scale() <= 0) return;
        for (int i = 0; i < layout.codePoints().length; i++) {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(cx + layout.centers()[i], cy, 0);
                pose.scale(layout.scale(), layout.scale(), 1);

                graphics.drawString(font, glyph(layout.codePoints()[i]),
                        Math.round(-layout.widths()[i] / 2), Math.round(-9.0F / 2),
                        opacity << 24 | rgb & 0xFFFFFF, false);
            } finally {
                pose.popPose();
            }
        }
    }

    public static void column(GuiGraphics graphics, String text, float cx, float top, float plainScale,
                              float leading, int rgb, float alpha) {
        float y = top;
        for (int codePoint : text.codePoints().toArray()) {
            if (codePoint == ' ') {
                y += leading * 0.6F;
            } else {
                draw(graphics, Character.toString(codePoint), cx, y, plainScale, rgb, alpha, 0,
                        Float.POSITIVE_INFINITY);
                y += leading;
            }
        }
    }

    public record Layout(int[] codePoints, float[] widths, float[] centers, float scale, float width) { }
}
