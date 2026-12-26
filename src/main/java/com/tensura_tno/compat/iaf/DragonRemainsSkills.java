package com.tensura_tno.compat.iaf;

import com.tensura_tno.compat.IceAndFireEntityCompat;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;

public final class DragonRemainsSkills {
    private static final ThreadLocal<Set<SkillStorage>> CLEANING = ThreadLocal.withInitial(
            () -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private DragonRemainsSkills() {
    }

    public static boolean shouldBlock(LivingEntity owner) {
        return owner != null && !owner.level().isClientSide()
                && IceAndFireEntityCompat.isConfirmedDragonRemains(owner);
    }

    public static boolean clearIfRemains(SkillStorage storage) {
        LivingEntity owner = storage.getOwner();
        if (!shouldBlock(owner)) {
            return false;
        }
        if (storage.getHeldSkills().isEmpty() && storage.getLearnedSkills().isEmpty()) {
            storage.clearActiveTick();
            return true;
        }

        Set<SkillStorage> cleaning = CLEANING.get();
        if (!cleaning.add(storage)) {
            return true;
        }
        try {
            if (!storage.getHeldSkills().isEmpty()) {
                SkillStorage.removeTickingSkill(owner);
                storage.markDirty();
            }
            if (!storage.getLearnedSkills().isEmpty()) {
                for (ManasSkillInstance instance : List.copyOf(storage.getLearnedSkills())) {
                    storage.forgetSkill(instance);
                }
            }
            storage.clearActiveTick();
            return true;
        } finally {
            cleaning.remove(storage);
            if (cleaning.isEmpty()) {
                CLEANING.remove();
            }
        }
    }
}
