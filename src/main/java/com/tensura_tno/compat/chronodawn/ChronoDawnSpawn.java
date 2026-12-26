package com.tensura_tno.compat.chronodawn;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;

public final class ChronoDawnSpawn {
    private static final ThreadLocal<Boolean> ACCEPTED = new ThreadLocal<>();

    private ChronoDawnSpawn() { }

    public static boolean attempt(Runnable spawn) {
        Boolean previous = ACCEPTED.get();
        ACCEPTED.set(false);
        try {
            spawn.run();
            return ACCEPTED.get();
        } finally {
            if (previous == null) ACCEPTED.remove();
            else ACCEPTED.set(previous);
        }
    }

    public static boolean observe(boolean success) {
        if (success && ACCEPTED.get() != null) ACCEPTED.set(true);
        return success;
    }

    public static final class ColossusPass {
        private final Set<BlockPos> attempted = new HashSet<>();
        private Runnable pendingMark;

        public boolean attempted(BlockPos center) {
            return attempted.contains(center);
        }

        public void defer(BlockPos center, Runnable mark) {
            attempted.add(center);
            pendingMark = mark;
        }

        public void spawn(Runnable spawn) {
            Runnable mark = pendingMark;
            pendingMark = null;
            if (attempt(spawn) && mark != null) mark.run();
        }
    }
}
