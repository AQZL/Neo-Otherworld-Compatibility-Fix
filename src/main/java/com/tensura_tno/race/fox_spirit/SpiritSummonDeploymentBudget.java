package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.ability.skill.SpiritSummonBalance;
import java.util.HashMap;
import java.util.Map;

final class SpiritSummonDeploymentBudget {
    private final int countLimit;
    private final int capacity;
    private final Map<String, Boolean> admittedTypes = new HashMap<>();
    private int count;
    private int usedSlots;

    SpiritSummonDeploymentBudget(int evolutionLevel) {
        countLimit = SpiritSummonBalance.countLimit(evolutionLevel);
        capacity = SpiritSummonBalance.capacity(evolutionLevel);
    }

    boolean admit(String entityId, int slots, boolean allowed) {
        if (!allowed || slots <= 0 || count >= countLimit || slots > capacity - usedSlots) return false;
        boolean strong = SpiritSummonBalance.isStrong(slots);
        Boolean existingStrong = admittedTypes.get(entityId);
        if (existingStrong != null && (strong || existingStrong)) return false;
        admittedTypes.put(entityId, strong);
        count++;
        usedSlots += slots;
        return true;
    }
}
