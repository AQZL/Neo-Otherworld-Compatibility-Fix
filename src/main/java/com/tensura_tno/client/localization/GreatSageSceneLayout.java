package com.tensura_tno.client.localization;

public final class GreatSageSceneLayout {
    private GreatSageSceneLayout() { }

    public static float spacedStep(int length) {
        return Math.min(0.2F, 0.8F / Math.max(1, length - 1));
    }

    public static float spacedStart(int length) {
        return 0.5F - spacedStep(length) * Math.max(0, length - 1) / 2.0F;
    }

    public static Column fitColumn(int length, float top, float scale, float leading, float screenHeight) {
        float gaps = Math.max(0, length - 1);
        float extent = gaps * leading + 24.0F * scale;
        float ratio = extent <= 0 ? 1.0F : Math.min(1.0F, screenHeight * 0.64F / extent);
        float center = top + gaps * leading / 2.0F;
        return new Column(center - gaps * leading * ratio / 2.0F, scale * ratio, leading * ratio);
    }

    public record Column(float top, float scale, float leading) { }
}
