package com.tensura_tno.client.compat;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.compat.greatsage.GreatSageCompat;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.lang.reflect.Method;

public final class GreatSageFullscreenState {
    private static boolean unavailable;

    private GreatSageFullscreenState() { }

    public static boolean active() {
        if (!GreatSageCompat.enabled() || unavailable) return false;
        Access api = AccessHolder.INSTANCE;
        if (api == null) return false;

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (api.reincarnationScene().isInstance(minecraft.screen)
                    || api.raphaelScreen().isInstance(minecraft.screen)
                    || Boolean.TRUE.equals(api.namingActive().invoke(null))) {
                return true;
            }
            if ((api.sageMenuScreen().isInstance(minecraft.screen)
                    || api.sageConsoleScreen().isInstance(minecraft.screen))
                    && Boolean.TRUE.equals(api.capstoneActive().invoke(null))) {
                return true;
            }
            if (!api.enableOverlay().get()
                    || (minecraft.options.hideGui && !api.showWithHiddenHud().get())) {
                return false;
            }

            Object announcement = api.current().invoke(null);
            if (announcement == null) return false;

            return Boolean.TRUE.equals(api.ceremonyHandles().invoke(null, announcement))
                    || !Boolean.TRUE.equals(api.compact().invoke(null, api.topTier().invoke(announcement)))
                    || api.ceremony().invoke(announcement) != null
                    || api.evolution().invoke(announcement) != null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            disable(failure);
            return false;
        }
    }

    private static Access discover() {
        try {
            Class<?> manager = type("client.AnnouncementManager");
            Class<?> announcement = type("client.Announcement");
            Class<?> config = type("GreatSageConfig");
            return new Access(
                    type("client.ReincarnationScene"), type("client.RaphaelScreen"),
                    type("client.SageMenuScreen"), type("client.SageConsoleScreen"),
                    method(type("client.CapstoneBreak"), "active"),
                    method(type("client.NamingCinematic"), "active"),
                    method(manager, "current"),
                    (ModConfigSpec.BooleanValue) config.getField("ENABLE_OVERLAY").get(null),
                    (ModConfigSpec.BooleanValue) config.getField("SHOW_WITH_HIDDEN_HUD").get(null),
                    method(type("client.CeremonyScene"), "handles", announcement),
                    method(config, "compact", String.class),
                    method(announcement, "topTier"),
                    method(announcement, "ceremony"),
                    method(announcement, "evolution"));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            disable(failure);
            return null;
        }
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName("dev.dedek.greatsage." + name, false,
                GreatSageFullscreenState.class.getClassLoader());
    }

    private static Method method(Class<?> owner, String name, Class<?>... arguments)
            throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, arguments);
        if (!method.trySetAccessible()) throw new IllegalAccessException(owner.getName() + "." + name);
        return method;
    }

    private static void disable(Throwable failure) {
        if (!unavailable) {
            unavailable = true;
            TensuraTNOMod.LOGGER.warn("Cannot detect Great Sage's full-screen presentations for Jade", failure);
        }
    }

    private static final class AccessHolder {
        private static final Access INSTANCE = discover();
    }

    private record Access(Class<?> reincarnationScene, Class<?> raphaelScreen,
                          Class<?> sageMenuScreen, Class<?> sageConsoleScreen, Method capstoneActive,
                          Method namingActive,
                          Method current, ModConfigSpec.BooleanValue enableOverlay,
                          ModConfigSpec.BooleanValue showWithHiddenHud, Method ceremonyHandles,
                          Method compact, Method topTier, Method ceremony, Method evolution) { }
}
