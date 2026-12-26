package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public abstract class RacePlayerRenderer<T extends RacePlayerAnimatable> extends GeoObjectRenderer<T> {
    private static final Color GHOST = Color.ofRGBA(255, 255, 255, 38);
    private boolean hideBody;
    private boolean ghost;

    RacePlayerRenderer(GeoModel<T> model) { super(model); }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        LesserDaemonRenderer.renderLesser(event);
        if (!event.isCanceled()) DirewolfRenderer.renderWolf(event);
        if (!event.isCanceled()) AntRenderer.renderAnt(event);
        if (!event.isCanceled()) BeeRenderer.renderBee(event);
        if (!event.isCanceled()) BeetleRenderer.renderBeetle(event);
        if (!event.isCanceled()) MantisRenderer.renderMantis(event);
        if (!event.isCanceled()) CentipedeRenderer.renderCentipede(event);
        if (!event.isCanceled()) ScorpionRenderer.renderScorpion(event);
        if (!event.isCanceled()) SculkRenderer.renderSculk(event);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof Player player) {
            var id = player.getUUID();
            WightRenderer.forget(id);
            PlayerSlimeRenderManager.forget(id);
            PlayerFoxSpiritRenderManager.forget(id);
            PlayerLizardmanRenderManager.forget(id);
            PlayerOrcRenderManager.forget(id);
            HarpyRenderer.forget(id);
            DaemonPlayer.forget(player);
            FairyPlayer.forget(player);
            BeastfolkPlayer.forget(player);
            DirewolfPlayer.forget(player);
            AntPlayer.forget(player);
            AntAccessoryLayer.forget(player);
            BeePlayer.forget(player);
            BeeAccessoryLayer.forget(player);
            BeetlePlayer.forget(player);
            MantisPlayer.forget(player);
            CentipedePlayer.forget(player);
            CentipedeAccessoryLayer.forget(player);
            ScorpionPlayer.forget(player);
            SculkPlayer.forget(player);
            InsectLimbLayer.forget(player);
        }
    }

    final void renderPlayer(PoseStack pose, T proxy, MultiBufferSource buffers, int light, float partial) {
        Minecraft client = Minecraft.getInstance();
        Player p = proxy.getPlayer();
        var texture = getTextureLocation(proxy);
        ghost = p.isInvisible() && !p.isInvisibleTo(client.player);
        boolean outline = p.isInvisible() && !ghost && client.shouldEntityAppearGlowing(p);
        hideBody = p.isInvisible() && !ghost && !outline;
        if (hideBody && getRenderLayers().isEmpty()) return;
        RenderType type = ghost ? RenderType.entityTranslucent(texture)
                : outline ? RenderType.outline(texture) : getRenderType(proxy, texture, buffers, partial);

        render(pose, proxy, buffers, type, buffers.getBuffer(type), light, partial);
    }

    @Override public final long getInstanceId(T proxy) { return proxy.getInstanceId(); }
    @Override public final Color getRenderColor(T proxy, float partial, int light) { return ghost ? GHOST : Color.WHITE; }
    @Override public final int getPackedOverlay(T proxy, float u, float partial) {
        return LivingEntityRenderer.getOverlayCoords(proxy.getPlayer(), u);
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int color) {
        if (!hideBody) super.renderCubesOfBone(pose, bone, buffer, light, overlay, color);
    }

    @Override
    public final void preRender(PoseStack pose, T proxy, BakedGeoModel model, MultiBufferSource buffers,
                                VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
        if (reRender) return;
        objectRenderTranslations.set(pose.last().pose());
        Player p = proxy.getPlayer();
        if (p.isSleeping()) {
            var side = p.getBedOrientation();
            if (side != null) {
                float eye = p.getEyeHeight(Pose.STANDING) - 0.1f;
                pose.translate(-side.getStepX() * eye, 0, -side.getStepZ() * eye);
                pose.mulPose(Axis.YP.rotationDegrees(90 - side.toYRot()));
            }
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180 - RacePlayerAnimatable.bodyYaw(p, partial)));
            if (p.deathTime > 0 && rotateOnDeath()) {
                float t = Mth.clamp((p.deathTime + partial - 1) * 0.08f, 0, 1);
                pose.mulPose(Axis.ZP.rotationDegrees(90 * Mth.sqrt(t)));
            }
        }
        float scale = preparePose(pose, p, partial);
        scaleModelForRender(scale, scale, pose, proxy, model, false, partial, light, overlay);
    }

    boolean rotateOnDeath() { return true; }

    abstract float preparePose(PoseStack pose, Player p, float partial);
}
