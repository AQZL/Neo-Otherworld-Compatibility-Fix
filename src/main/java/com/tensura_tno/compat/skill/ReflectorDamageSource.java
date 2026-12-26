package com.tensura_tno.compat.skill;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public interface ReflectorDamageSource extends Cloneable {
    DamageSource tensuraTno$copyForCounter(LivingEntity reflector);
}
