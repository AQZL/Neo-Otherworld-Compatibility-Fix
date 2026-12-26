package com.tensura_tno.client.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid = "tensura_tno", value = Dist.CLIENT)
public final class MoreSkillsVfxFrame {
    private static final Map<String, Boolean> DECISIONS = new Object2ObjectOpenHashMap<>();
    private static volatile Thread renderThread;

    private MoreSkillsVfxFrame() {}

    @SubscribeEvent
    public static void begin(RenderFrameEvent.Pre event) {
        DECISIONS.clear();
        renderThread = Thread.currentThread();
    }

    @SubscribeEvent
    public static void end(RenderFrameEvent.Post event) {
        renderThread = null;
        DECISIONS.clear();
    }

    public static void invalidate() {
        if (Thread.currentThread() == renderThread) DECISIONS.clear();
    }

    public static boolean allowed(String id, Operation<Boolean> original) {
        if (Thread.currentThread() != renderThread || id == null) {
            return original.call(id);
        }
        Boolean decision = DECISIONS.get(id);
        if (decision != null) return decision;
        boolean result = original.call(id);
        if (DECISIONS.size() < 256) DECISIONS.put(id, result);
        return result;
    }
}
