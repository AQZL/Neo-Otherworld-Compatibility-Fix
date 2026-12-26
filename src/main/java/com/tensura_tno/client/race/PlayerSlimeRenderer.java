package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class PlayerSlimeRenderer extends RacePlayerRenderer<PlayerSlimeAnimatable> {
    private static final float WORLD_SCALE = 0.6f / 1.75f;
    private static final float INVENTORY_SCALE = 0.08f;

    public PlayerSlimeRenderer() { super(new PlayerSlimeGeoModel()); }

    @Override
    float preparePose(PoseStack pose, Player p, float partial) {
        var client = Minecraft.getInstance();

        if (p == client.player && client.screen instanceof AbstractContainerScreen<?>
                && !(client.screen instanceof ReincarnationScreen) && pose.last().pose().determinant3x3() < 0) {
            return INVENTORY_SCALE;
        }
        if (p.isAutoSpinAttack()) pose.mulPose(Axis.ZP.rotationDegrees((p.tickCount + partial) * -75));
        if (!p.isSleeping() && !p.isDeadOrDying()) {
            if (!RacePlayerAnimatable.shouldSit(p) && !p.isInWaterOrBubble()
                    && (p.isCrouching() || p.isShiftKeyDown() || p.isVisuallySwimming())) {
                pose.scale(0.8f, 0.8f, 0.8f);
            }
            float swing = Mth.sin(Mth.PI * p.getAttackAnim(partial));
            pose.scale(1 + 0.08f * swing, 1 - 0.16f * swing, 1 + 0.12f * swing);
        }
        return WORLD_SCALE;
    }
}
