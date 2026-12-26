package com.tensura_tno.client.compat;

import java.util.Set;

public final class GreatSageBlockedSkills {
    private static volatile Set<String> blocked = Set.of();

    private GreatSageBlockedSkills() { }

    public static void replace(Set<String> ids) {
        blocked = Set.copyOf(ids);
    }

    public static Set<String> snapshot() {
        return blocked;
    }
}
