package com.tensura_tno.client.compat;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.compat.greatsage.GreatSageCompat;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class GreatSageReincarnationVoice {
    private static boolean unavailable;

    private GreatSageReincarnationVoice() { }

    public static boolean enabled() {
        return GreatSageCompat.enabled()
                && TensuraTNOCompatConfig.isTensuraReincarnationScreenEnabled();
    }

    public static void open() {
        speak("shuzoku_sentaku", "kouho_teiji");
    }

    public static void step() {
        Access api = access();
        if (api != null) invoke(api.play(), "sfx.ui_step", 0.6F);
    }

    public static boolean active() {
        Access api = access();
        return api != null && Boolean.TRUE.equals(invoke(api.active()));
    }

    public static void commentPath(boolean hard) {
        speak(hard ? "kono_michi_wa_kewashii" : "kono_michi_wa_yasashii");
    }

    public static void confirm() {
        Access api = access();
        if (api == null) return;
        invoke(api.play(), "sfx.ui_select", 0.7F);
        speak("kakutei_kakunin");
    }

    public static void complete() {
        Access api = access();
        if (api == null) return;
        invoke(api.play(), "sfx.ui_confirm", 0.8F);
        speak("kakutei", "tensei_kanryou", "sekai_e", "kouun_o");
    }

    public static void cancel() {
        Access api = access();
        if (api == null) return;
        invoke(api.play(), "sfx.ui_back", 0.6F);
        speak("iie");
    }

    private static void speak(String... lines) {
        Access api = access();
        if (api == null) return;
        List<String> clips = new ArrayList<>(lines.length);
        MutableComponent subtitle = Component.empty();
        for (String line : lines) {
            if (!clips.isEmpty()) subtitle.append(" ");
            clips.add("world." + line);
            subtitle.append(Component.translatable("greatsage.voice." + line));
        }

        invoke(api.reply(), clips, subtitle);
    }

    @SubscribeEvent
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof ReincarnationScreen)) return;
        Access api = access();
        if (api == null || !Boolean.TRUE.equals(invoke(api.active()))) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Minecraft minecraft = Minecraft.getInstance();
        GreatSageHudDepth.renderAboveHud(graphics.pose(), minecraft.gui.getLayerCount(), graphics::flush,
                () -> renderVoiceHud(api, graphics));
    }

    private static void renderVoiceHud(Access api, GuiGraphics graphics) {
        float radius = Math.min(22.0F, Math.min(graphics.guiWidth(), graphics.guiHeight()) * 0.055F);

        float centerX = radius + 18.0F;
        float centerY = graphics.guiHeight() - radius - 18.0F;
        float dialogueLeft = centerX + radius * 1.7F;
        float dialogueTop = centerY - radius * 1.6F;
        float time = (float) (Util.getMillis() % 1_000_000L);
        invoke(api.ensureTextures());
        graphics.flush();
        try {
            invoke(api.beginAdditive());

            invoke(api.renderCore(), graphics, centerX, centerY, radius, time,
                    1.0F, 0.72F, 9431488, 0.0F);
        } finally {
            invoke(api.endAdditive(), graphics);
        }
        graphics.flush();

        invoke(api.renderDialogue(), graphics, dialogueLeft, dialogueTop, 1.0F);
    }

    private static Access access() {
        return enabled() && !unavailable ? AccessHolder.INSTANCE : null;
    }

    private static Object invoke(Method method, Object... args) {
        try {
            return method.invoke(null, args);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disable(exception);
            return null;
        }
    }

    private static void disable(Exception exception) {
        if (!unavailable) {
            TensuraTNOMod.LOGGER.warn("Cannot use Great Sage's voice on the native race screen", exception);
            unavailable = true;
        }
    }

    private static Access discover() {
        try {
            Class<?> dialogue = Class.forName("dev.dedek.greatsage.client.SageDialogue");
            Class<?> core = Class.forName("dev.dedek.greatsage.client.SageCore");
            Class<?> light = Class.forName("dev.dedek.greatsage.client.LightFx");
            return new Access(
                    method(dialogue, "reply", List.class, Component.class),
                    method(dialogue, "play", String.class, float.class),
                    method(dialogue, "active"),
                    method(core, "render", GuiGraphics.class, float.class, float.class, float.class,
                            float.class, float.class, float.class, int.class, float.class),
                    method(dialogue, "render", GuiGraphics.class, float.class, float.class, float.class),
                    method(light, "ensureTextures"),
                    method(light, "beginAdditive"),
                    method(light, "endAdditive", GuiGraphics.class));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            disable(exception);
            return null;
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... arguments) throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, arguments);
        if (!method.trySetAccessible()) throw new IllegalAccessException(owner.getName() + "." + name);
        return method;
    }

    private static final class AccessHolder {
        private static final Access INSTANCE = discover();
    }

    private record Access(Method reply, Method play, Method active, Method renderCore,
                          Method renderDialogue, Method ensureTextures, Method beginAdditive,
                          Method endAdditive) { }
}
