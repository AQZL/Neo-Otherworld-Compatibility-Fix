package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Items;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtil;

final class BipedRaceElytraLayer<T extends BipedRaceAnimatable> extends GeoRenderLayer<T> {
    private static final ResourceLocation DEFAULT = ResourceLocation.withDefaultNamespace("textures/entity/elytra.png");
    private final ElytraModel<Player> wings = new ElytraModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.ELYTRA));
    private final String chest;
    private final float up, back, scale;

    BipedRaceElytraLayer(GeoRenderer<T> renderer, String chest, float up, float back, float scale) {
        super(renderer);
        this.chest = chest;
        this.up = up / 16;
        this.back = back / 16;
        this.scale = scale;
    }

    @Override
    public void renderForBone(PoseStack pose, T proxy, GeoBone bone, RenderType type, MultiBufferSource buffers,
                              VertexConsumer buffer, float partial, int light, int overlay) {
        if (!chest.equals(bone.getName())) return;
        Player player = proxy.getPlayer();
        var stack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!stack.is(Items.ELYTRA)) return;
        pose.pushPose();
        RenderUtil.translateToPivotPoint(pose, bone);
        pose.translate(0, up, back);
        pose.scale(-scale, -scale, scale);
        wings.young = player.isBaby();
        wings.setupAnim(player, 0, 0, player.tickCount + partial, 0, 0);
        var vertices = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(texture(player)), stack.hasFoil());
        wings.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static ResourceLocation texture(Player player) {
        if (player instanceof AbstractClientPlayer client) {
            var skin = client.getSkin();
            if (skin.elytraTexture() != null) return skin.elytraTexture();
            if (skin.capeTexture() != null && player.isModelPartShown(PlayerModelPart.CAPE)) return skin.capeTexture();
        }
        return DEFAULT;
    }
}
