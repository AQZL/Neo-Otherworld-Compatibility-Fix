package com.tensura_tno.compat.greatsage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GreatSageSceneLease {
    public static final long MAX_TICKS = 3_600;
    private final Map<UUID, Window> windows = new HashMap<>();

    public void expect(UUID player, long now) {
        windows.put(player, new Window(now, now + MAX_TICKS));
    }

    public void report(UUID player, boolean active) {
        if (!active) forget(player);
    }

    public boolean guarded(UUID player, long now) {
        Window window = windows.get(player);
        if (window == null) return false;
        if (now < window.started || now >= window.until) {
            forget(player);
            return false;
        }
        return true;
    }

    public void forget(UUID player) {
        windows.remove(player);
    }

    public void clear() {
        windows.clear();
    }

    private record Window(long started, long until) { }
}
