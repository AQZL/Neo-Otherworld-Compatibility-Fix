package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.cache.object.GeoBone;

public final class PlayerFoxSpiritRenderer extends RacePlayerRenderer<PlayerFoxSpiritAnimatable> {
    public PlayerFoxSpiritRenderer() {
        super(new PlayerFoxSpiritGeoModel());

        addRenderLayer(new MouthItemLayer<>(this, 0, 0, 0.88f));
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int color) {
        int brightness = switch (bone.getName()) {
            case "right_wisp", "left_wisp", "right_blaze", "left_blaze", "right_ember", "left_ember"
                    -> getAnimatable().getPlayer().isInvisible() ? light : LightTexture.FULL_BRIGHT;
            default -> light;
        };
        super.renderCubesOfBone(pose, bone, buffer, brightness, overlay, color);
    }

    @Override
    float preparePose(PoseStack pose, Player p, float partial) {
        float scale = p.getScale();
        if (p.isSleeping()) {
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else if (p.isFallFlying() || p.isAutoSpinAttack() || p.isSwimming()) {
            pose.translate(0, 0.45f * scale, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-p.getViewXRot(partial)));
            if (p.isAutoSpinAttack()) pose.mulPose(Axis.ZP.rotationDegrees((p.tickCount + partial) * -75));
            pose.translate(0, -0.65f * scale, 0);
        } else {
            if (p.isCrouching()) pose.translate(0, 0.125f * scale, 0);
            if (p.isVisuallyCrawling()) pose.scale(1, 0.75f, 1);
        }
        return scale;
    }
}
