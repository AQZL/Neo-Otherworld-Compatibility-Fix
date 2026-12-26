package com.tensura_tno.client.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL30C;

@EventBusSubscriber(modid = "tensura_tno", value = Dist.CLIENT)
public final class TensuraHudPortrait {
    private static final Matrix4f LAST_POSE = new Matrix4f();
    private static final int[] VIEWPORT = new int[4];
    private static final float[] CLEAR_COLOR = new float[4];
    private static TextureTarget texture;
    private static WeakReference<LivingEntity> lastPlayer;
    private static Layout lastLayout;
    private static int lastTick;
    private static long captured;
    private static boolean busy;
    private static boolean unavailable;

    private TensuraHudPortrait() {}

    public static void draw(GuiGraphics gui, LivingEntity entity, float left, float top, float right, float bottom,
                            float scale, float yaw, float pitch, boolean clip, Runnable drawModel) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        Matrix4f pose = gui.pose().last().pose();
        if (busy || unavailable || clip || entity != mc.player || mc.screen != null || mc.getOverlay() != null
                || !RenderSystem.isOnRenderThread() || entity.isInvisible() || entity.isSpectator()
                || entity.hurtTime > 0 || entity.isOnFire() || entity.isUsingItem()
                || RimuruPlushShaderCompat.useVanillaRenderType() || !standardGui(mc, main, pose)) {
            lastPlayer = null;
            drawModel.run();
            return;
        }

        float pixels = (float) mc.getWindow().getGuiScale();

        int side = ((int) Math.ceil(96 * pixels * pose.m00()) + 15) & ~15;
        if (side < 16 || side > 1024) {
            lastPlayer = null;
            drawModel.run();
            return;
        }
        int x = Math.round((pose.m30() + (left + right) * 0.5f * pose.m00()) * pixels) - side / 2;
        int y = Math.round((pose.m31() + (top + bottom) * 0.5f * pose.m11()) * pixels) - side / 2;
        Layout layout = new Layout(main.viewWidth, main.viewHeight, pixels, x, y, side, scale, yaw, pitch);
        gui.flush();
        long now = System.nanoTime();
        boolean samePlayer = lastPlayer != null && lastPlayer.refersTo(entity);
        if (!samePlayer || entity.tickCount != lastTick || now - captured >= 50_000_000L
                || !layout.equals(lastLayout) || !LAST_POSE.equals(pose)) {
            lastLayout = null;
            if (!capture(layout, drawModel)) {
                drawModel.run();
                return;
            }
            LAST_POSE.set(pose);
            if (!samePlayer) lastPlayer = new WeakReference<>(entity);
            lastLayout = layout;
            lastTick = entity.tickCount;
            captured = now;
        }
        composite(layout, pose.m32() + 50 * pose.m22());
    }

    private static boolean standardGui(Minecraft mc, RenderTarget main, Matrix4f pose) {
        if (main.viewWidth != mc.getWindow().getWidth() || main.viewHeight != mc.getWindow().getHeight()
                || pose.m00() <= 0 || pose.m00() != pose.m11() || pose.m01() != 0 || pose.m10() != 0
                || pose.m02() != 0 || pose.m12() != 0 || pose.m20() != 0 || pose.m21() != 0
                || GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST)) return false;
        GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, VIEWPORT);
        return VIEWPORT[0] == 0 && VIEWPORT[1] == 0 && VIEWPORT[2] == main.viewWidth && VIEWPORT[3] == main.viewHeight;
    }

    private static boolean capture(Layout layout, Runnable drawModel) {
        int target = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
        if (target != GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING)) return false;
        GL11C.glGetFloatv(GL11C.GL_COLOR_CLEAR_VALUE, CLEAR_COLOR);
        busy = true;
        try {
            try {
                if (texture == null) {
                    texture = new TextureTarget(layout.side, layout.side, true, Minecraft.ON_OSX);
                    texture.setClearColor(0, 0, 0, 0);
                } else if (texture.width != layout.side) {
                    texture.resize(layout.side, layout.side, Minecraft.ON_OSX);
                }
                texture.clear(Minecraft.ON_OSX);
                texture.bindWrite(false);
                RenderSystem.viewport(-layout.x, layout.y + layout.side - layout.height, layout.width, layout.height);
            } catch (RuntimeException allocationFailure) {
                unavailable = true;
                LogUtils.getLogger().warn("TNO could not create the HUD portrait target, using Tensura rendering", allocationFailure);
                return false;
            }
            drawModel.run();
            return true;
        } finally {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, target);
            RenderSystem.viewport(0, 0, layout.width, layout.height);
            RenderSystem.clearColor(CLEAR_COLOR[0], CLEAR_COLOR[1], CLEAR_COLOR[2], CLEAR_COLOR[3]);
            busy = false;
        }
    }

    private static void composite(Layout layout, float z) {
        float x0 = layout.x / layout.pixels;
        float y0 = layout.y / layout.pixels;
        float x1 = (layout.x + layout.side) / layout.pixels;
        float y1 = (layout.y + layout.side) / layout.pixels;
        int previousTexture = RenderSystem.getShaderTexture(0);
        var previousShader = RenderSystem.getShader();
        boolean blend = GL11C.glIsEnabled(GL11C.GL_BLEND);
        boolean depth = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
        int src = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_RGB);
        int dst = GL11C.glGetInteger(GL14C.GL_BLEND_DST_RGB);
        int srcAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_DST_ALPHA);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        try {
            RenderSystem.blendFuncSeparate(GL11C.GL_ONE, GL11C.GL_ONE_MINUS_SRC_ALPHA,
                    GL11C.GL_ONE, GL11C.GL_ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, texture.getColorTextureId());
            var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            buffer.addVertex(x0, y0, z).setUv(0, 1);
            buffer.addVertex(x0, y1, z).setUv(0, 0);
            buffer.addVertex(x1, y1, z).setUv(1, 0);
            buffer.addVertex(x1, y0, z).setUv(1, 1);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        } finally {
            RenderSystem.setShaderTexture(0, previousTexture);
            RenderSystem.setShader(() -> previousShader);
            RenderSystem.blendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (!blend) RenderSystem.disableBlend();
            if (depth) RenderSystem.enableDepthTest();
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastPlayer = null;
        unavailable = false;
        if (texture != null) {
            texture.destroyBuffers();
            texture = null;
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private record Layout(int width, int height, float pixels, int x, int y, int side, float scale, float yaw, float pitch) {}
}
