package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.client.race.WightPattern.Part;
import com.tensura_tno.race.RaceModelFamily;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Skeleton;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WightRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png");
    private static final Map<UUID, WightRenderer> MODELS = new HashMap<>();
    private static SkeletonModel<Skeleton> skeleton;
    private final WightMesh[] pieces = new WightMesh[WightPattern.PARTS.length];
    private final boolean slim;

    public static void bake(EntityModelSet models) {
        MODELS.clear();
        skeleton = new SkeletonModel<>(models.bakeLayer(ModelLayers.SKELETON));
    }

    static void forget(UUID id) { MODELS.remove(id); }

    private WightRenderer(UUID id, boolean slim, PlayerModel<?> model) {
        this.slim = slim;
        var pattern = WightPattern.forPlayer(id);
        for (Part part : WightPattern.PARTS) {
            pieces[part.ordinal()] = new WightMesh(pattern, part, part.width(slim), part.base.apply(model),
                    part.wear.apply(model), part.base.apply(skeleton));
        }
    }

    private static WightRenderer forPlayer(AbstractClientPlayer player, PlayerModel<?> model) {
        UUID id = player.getUUID();
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        var renderer = MODELS.get(id);
        if (renderer == null || renderer.slim != slim) {
            renderer = new WightRenderer(id, slim, model);
            MODELS.put(id, renderer);
        }
        return renderer;
    }

    public static boolean appliesTo(AbstractClientPlayer player) {
        return skeleton != null && TensuraTNOCompatConfig.isRacePlayerModelsEnabled() && !player.isSpectator()
                && PlayerAccessoryLayer.matches(player, RaceModelFamily.WIGHT);
    }

    public static void render(AbstractClientPlayer player, PlayerModel<?> model, PoseStack pose, VertexConsumer skin,
                              MultiBufferSource buffers, RenderType type, int light, int overlay, int color) {
        var renderer = forPlayer(player, model);
        renderer.draw(model, pose, skin, light, overlay, color, false);

        RenderType bones = type.isOutline() ? RenderType.outline(TEXTURE)
                : (color >>> 24) < 255 ? RenderType.itemEntityTranslucentCull(TEXTURE) : skeleton.renderType(TEXTURE);
        renderer.draw(model, pose, buffers.getBuffer(bones), light, overlay, color, true);
    }

    private void draw(PlayerModel<?> model, PoseStack pose, VertexConsumer vertices,
                      int light, int overlay, int color, boolean bones) {
        for (Part part : WightPattern.PARTS) {
            var piece = pieces[part.ordinal()];
            var base = part.base.apply(model);
            if (!base.visible || base.skipDraw) continue;
            if (model.young) {
                pose.pushPose();
                float scale = part == Part.HEAD ? 0.75f : 0.5f;
                pose.scale(scale, scale, scale);
                pose.translate(0, part == Part.HEAD ? 1 : 1.5f, 0);
            }
            WightMesh.draw(bones ? piece.bone : piece.skin, base, pose, vertices, light, overlay, color);
            if (!bones) WightMesh.draw(piece.wear, part.wear.apply(model), pose, vertices, light, overlay, color);
            if (model.young) pose.popPose();
        }
    }

    public static void renderHand(AbstractClientPlayer player, PlayerModel<?> model, ModelPart arm,
                                  PoseStack pose, MultiBufferSource buffers, int light) {
        Part part = arm == model.rightArm ? Part.RIGHT_ARM : Part.LEFT_ARM;
        var piece = forPlayer(player, model).pieces[part.ordinal()];
        var texture = player.getSkin().texture();
        WightMesh.draw(piece.skin, arm, pose, buffers.getBuffer(RenderType.entitySolid(texture)), light, OverlayTexture.NO_OVERLAY, -1);
        WightMesh.draw(piece.bone, arm, pose, buffers.getBuffer(skeleton.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        if (part.wear.apply(model).visible && !part.wear.apply(model).skipDraw) {
            WightMesh.draw(piece.wear, arm, pose, buffers.getBuffer(RenderType.entityTranslucent(texture)), light, OverlayTexture.NO_OVERLAY, -1);
        }
    }

    public static ArmedModel handModel(AbstractClientPlayer player, PlayerModel<?> model, HumanoidArm side) {
        if (!appliesTo(player)) return model;
        Part part = side == HumanoidArm.RIGHT ? Part.RIGHT_ARM : Part.LEFT_ARM;
        if (!forPlayer(player, model).pieces[part.ordinal()].boneGrip) return model;
        part.base.apply(skeleton).copyFrom(part.base.apply(model));
        return skeleton;
    }
}
