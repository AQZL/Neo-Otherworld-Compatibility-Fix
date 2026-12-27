package com.tensura_tno.client.compat;

import com.tensura_tno.TensuraTNOMod;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = "tensura_tno", value = Dist.CLIENT)
public final class MoreSkillsElfariaLevelEvents {
    private static final String FX = "com.github.wal_bos.moreskills.client.fx.";
    private static boolean warned;

    private MoreSkillsElfariaLevelEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ClientLevel level) || Minecraft.getInstance().level != level) return;
        MoreSkillsElfariaVfxOptimizer.endFrame();
        clear("ElfariaMyrdasFridolieteVfxClient", "BARRIERS", "Barrier");
        clear("ElfariaMyrdasFridolieteVfxClient", "FIELDS", "FreezeField");
        clear("ElfariaFruzelCardeneiaVfxClient", "SPIKES", "Spike");
        clear("ElfariaGlaciaLastAlbisVfxClient", "PHOENIXES", "Phoenix");
        clear("ElfariaGlaciaLastAlbisVfxClient", "BURSTS", "Burst");
        clear("ElfariaGlaciaLastAlbisVfxClient", "PENDING_BURSTS", "PendingBurst");
        clear("ElfariaStellasNateaVfxClient", "CHARGES", "Charge");
        clear("ElfariaStellasNateaVfxClient", "STRIKES", "Strike");
        clear("ElfariaStellasNateaVfxClient", "FREEZE_FIELDS", "FreezeField");
        clear("ElfariaStellasNateaVfxClient", "FROZEN_SURFACES", "FrozenSurface");
        clear("ElfariaPassiveIceStepsVfxClient", "STEPS", "Step");
        clear("ElfariaPassiveIceStepsVfxClient", "REVIVE_AURAS", "ReviveAura");
        clear("ElfariaArsWeissBloomVfxClient", "BLOOMS", "Bloom");
        clear("ElfariaOpIceShineVfxClient", "STORMS", "Storm");
        clear("ElfariaOpIceShineVfxClient", "FLIGHTS", "Flight");
    }

    private static void clear(String name, String field, String effect) {
        try {
            Class<?> renderer = Class.forName(FX + name, false, MoreSkillsElfariaLevelEvents.class.getClassLoader());
            removeEffects(renderer, field, effect);
        } catch (ClassNotFoundException | NoSuchFieldException ignored) {
        } catch (IllegalAccessException | RuntimeException | LinkageError failure) {
            if (!warned) {
                warned = true;
                TensuraTNOMod.LOGGER.warn("[TensuraTNO] Could not clear Elfaria effects in {}.{}", name, field, failure);
            }
        }
    }

    static void removeEffects(Class<?> renderer, String name, String effect) throws NoSuchFieldException, IllegalAccessException {
        var field = renderer.getDeclaredField(name);
        int flags = field.getModifiers();
        if (!Modifier.isStatic(flags) || !Modifier.isFinal(flags) || field.getType() != List.class
                || !field.trySetAccessible() || !(field.get(null) instanceof List<?> list) || list.isEmpty()) return;
        String expected = renderer.getName() + "$" + effect;
        list.removeIf(value -> value != null && value.getClass().getName().equals(expected));
    }
}
