package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOMod;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtil;

final class InsectArm {
    static boolean render(GeoRenderer<?> renderer, InsectLimbAnimation.Rig rig, ModelPart arm, boolean left,
                          PoseStack pose, MultiBufferSource buffers, int light) {
        var model = GeckoLibCache.getBakedModels().get(ResourceLocation.fromNamespaceAndPath(
                TensuraTNOMod.MOD_ID, "geo/entity/" + rig.name + ".geo.json"));
        if (model == null) return false;
        var root = model.getBone((left ? "left_" : "right_") + (rig.winged ? "brachium" : "palp")).orElse(null);
        if (root == null) return false;
        var texture = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/entity/" + rig.name + ".png");
        pose.pushPose();
        try {
            arm.translateAndRotate(pose);
            pose.translate((left ? 1 : -1) / 16f, -1 / 16f, 1 / 16f);

            float pitch = switch (rig) {
                case SCORPION_BODY -> 76;
                case SCORPION -> 16;
                case MANTIS -> 24;
                case BEETLE -> 8;
            };
            float roll = switch (rig) {
                case SCORPION_BODY -> 9;
                case MANTIS -> 14;
                default -> 0;
            };
            pose.mulPose(Axis.ZP.rotationDegrees(left ? roll : -roll));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.scale(-1, -1, 1);
            RenderUtil.translateAwayFromPivotPoint(pose, root);
            draw(renderer, pose, root, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light);
        } finally { pose.popPose(); }
        return true;
    }

    static void draw(GeoRenderer<?> renderer, PoseStack pose, GeoBone part, VertexConsumer vertices, int light) {
        for (var cube : part.getCubes()) {
            pose.pushPose();
            try { renderer.renderCube(pose, cube, vertices, light, OverlayTexture.NO_OVERLAY, -1); }
            finally { pose.popPose(); }
        }
        for (var child : part.getChildBones()) draw(renderer, pose, child, vertices, light);
    }
}
