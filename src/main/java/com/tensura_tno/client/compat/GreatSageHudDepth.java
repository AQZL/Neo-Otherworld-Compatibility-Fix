package com.tensura_tno.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.neoforged.neoforge.client.gui.GuiLayerManager;

public final class GreatSageHudDepth {
    private GreatSageHudDepth() { }

    public static void renderAboveHud(PoseStack pose, int layerCount, Runnable flush, Runnable render) {
        flush.run();
        pose.pushPose();
        try {
            float foregroundZ = Math.max(0.0F, (layerCount - 0.5F) * GuiLayerManager.Z_SEPARATION);
            pose.translate(0.0F, 0.0F, foregroundZ);
            try {
                render.run();
            } finally {
                flush.run();
            }
        } finally {
            pose.popPose();
        }
    }
}
