package com.tensura_tno.client;

import java.lang.reflect.Method;

import com.tensura_tno.TensuraTNOMod;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class BossesRiseCinematicWatchdog {
    private static final String MOD_ID = "block_factorys_bosses";
    private static final String CAMERA_CLASS =
            "net.unusual.block_factorys_bosses.client.camera.BossesRiseClientCinematicCamera";

    private static final int STUCK_TICKS_THRESHOLD = 35 * 20;

    private static final double MAX_TRACKED_DISTANCE = 80.0D;

    private static volatile Class<?> cameraClass;
    private static volatile Method isCameraActiveMethod;
    private static volatile Method getTrackedObjectMethod;
    private static volatile Method stopCinematicCameraMethod;

    private static volatile boolean disabled = false;

    private static int cinematicTicks = 0;

    private BossesRiseCinematicWatchdog() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (disabled) return;
        if (!ModList.get().isLoaded(MOD_ID)) {
            disabled = true;
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.player.LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            cinematicTicks = 0;
            return;
        }
        String playerName = player.getGameProfile().getName();
        Vec3 playerPos = player.position();

        try {
            ensureReflectionInitialized();

            boolean active = (Boolean) isCameraActiveMethod.invoke(null);
            if (!active) {
                cinematicTicks = 0;
                return;
            }

            cinematicTicks++;

            if (cinematicTicks >= STUCK_TICKS_THRESHOLD) {
                forceStop(playerName,
                        "cinematic camera stuck for " + cinematicTicks
                        + " ticks (>= " + STUCK_TICKS_THRESHOLD + "), forcing release");
                return;
            }

            Object tracked = getTrackedObjectMethod.invoke(null);
            if (tracked instanceof Entity entity) {
                Vec3 entityPos = entity.position();
                double dx = playerPos.x - entityPos.x;
                double dz = playerPos.z - entityPos.z;
                double horizontalSq = dx * dx + dz * dz;
                if (horizontalSq > MAX_TRACKED_DISTANCE * MAX_TRACKED_DISTANCE) {
                    forceStop(playerName,
                            "player ("
                            + String.format("%.1f", Math.sqrt(horizontalSq))
                            + " blocks from tracked target) > " + MAX_TRACKED_DISTANCE
                            + ", forcing release");
                }
            }
        } catch (ReflectiveOperationException e) {
            disabled = true;
            cinematicTicks = 0;
            TensuraTNOMod.LOGGER.error(
                    "[TensuraTNO] BossesRiseCinematicWatchdog disabled: reflection failed", e);
        }
    }

    private static void ensureReflectionInitialized() throws ReflectiveOperationException {
        if (cameraClass != null) return;
        Class<?> clazz = Class.forName(CAMERA_CLASS);
        cameraClass = clazz;
        isCameraActiveMethod = clazz.getMethod("isCameraActive");
        getTrackedObjectMethod = clazz.getMethod("getTrackedObject");
        stopCinematicCameraMethod = clazz.getMethod("stopCinematicCamera");
    }

    private static void forceStop(String playerName, String reason) {
        try {
            stopCinematicCameraMethod.invoke(null);
            cinematicTicks = 0;
            TensuraTNOMod.LOGGER.info(
                    "[TensuraTNO][BossesRiseWatchdog] {} (player={})",
                    reason, playerName);
        } catch (ReflectiveOperationException e) {
            disabled = true;
            TensuraTNOMod.LOGGER.error(
                    "[TensuraTNO] BossesRiseCinematicWatchdog forceStop failed", e);
        }
    }
}
