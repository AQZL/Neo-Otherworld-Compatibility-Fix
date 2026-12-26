package com.tensura_tno.compat.skill;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Supplier;

public final class ReflectorCounterGuard {
    private static final ThreadLocal<Set<Object>> ACTIVE = new ThreadLocal<>();

    private ReflectorCounterGuard() {
    }

    public static boolean isCountering(Object entity) {
        Set<Object> active = ACTIVE.get();
        return active != null && active.contains(entity);
    }

    public static <T> T duringCounter(Object entity, Supplier<T> hit) {
        Set<Object> active = ACTIVE.get();
        if (active == null) {
            active = Collections.newSetFromMap(new IdentityHashMap<>());
            ACTIVE.set(active);
        }
        boolean added = active.add(entity);
        try {
            return hit.get();
        } finally {
            if (added) active.remove(entity);
            if (active.isEmpty()) ACTIVE.remove();
        }
    }
}
