package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.model.GeoModel;

abstract class BipedRaceRenderer<T extends BipedRaceAnimatable> extends RacePlayerRenderer<T> {
    private final float height;
    private final float seatOffset;

    BipedRaceRenderer(GeoModel<T> model, float height, float seatOffset) {
        super(model);
        this.height = height;
        this.seatOffset = seatOffset;
    }

    @Override
    final float preparePose(PoseStack pose, Player p, float partial) {
        float scale = p.getScale();
        if (p.isSleeping()) {
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.mulPose(Axis.YP.rotationDegrees(270));
        } else if (RacePlayerAnimatable.shouldSit(p)) {
            pose.translate(0, seatOffset * scale, 0);
        } else if (p.isFallFlying() || p.isAutoSpinAttack()) {
            pose.translate(0, 0.3f * scale, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-90 - p.getViewXRot(partial)));
            if (p.isAutoSpinAttack()) pose.mulPose(Axis.YP.rotationDegrees((p.tickCount + partial) * -75));
            pose.translate(0, -0.9f * scale, 0);
        } else if (p.isVisuallySwimming() && p.isInWaterOrBubble()) {
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.clamp(p.getViewXRot(partial), -80, 80)));
        }
        return 1.8f * scale / height;
    }
}
