package com.tensura_tno.client.renderer;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class FoxSpiritRenderer extends GeoEntityRenderer<FoxSpiritEntity> {
    @Override
    public void render(FoxSpiritEntity fox, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int age = fox.leapAnimationAge();
        var owner = age >= 0 && age < 10 ? fox.getSummoner() : null;
        if (owner == null) {
            super.render(fox, yaw, partial, pose, buffers, light);
            return;
        }
        float t = Mth.clamp((age + partial) / 10, 0, 1);
        float size = Mth.lerp(t * t * (3 - 2 * t), owner.getScale() * 0.865F / 1.4F, 1);
        pose.pushPose();
        try {
            pose.scale(size, size, size);
            super.render(fox, yaw, partial, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }

    public FoxSpiritRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(
                ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "white_fox")));

        withScale(1.4F);
        shadowRadius = 0.3F;
    }
}
