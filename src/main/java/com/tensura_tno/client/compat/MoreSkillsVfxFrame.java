package com.tensura_tno.client.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class MoreSkillsVfxFrame {
    private static final Map<String, Boolean> DECISIONS = new Object2ObjectOpenHashMap<>();
    private static volatile Thread renderThread;

    static {
        NeoForge.EVENT_BUS.addListener(MoreSkillsVfxFrame::begin);
        NeoForge.EVENT_BUS.addListener(MoreSkillsVfxFrame::end);
    }

    private MoreSkillsVfxFrame() {}

    public static void begin(RenderFrameEvent.Pre event) {
        DECISIONS.clear();
        renderThread = Thread.currentThread();
    }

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
