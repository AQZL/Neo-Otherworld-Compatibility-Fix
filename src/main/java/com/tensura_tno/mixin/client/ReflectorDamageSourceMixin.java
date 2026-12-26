package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.skill.ReflectorDamageSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(DamageSource.class)
public abstract class ReflectorDamageSourceMixin implements ReflectorDamageSource {
    @Shadow @Final @Mutable private Entity causingEntity;

    @Override
    public DamageSource tensuraTno$copyForCounter(LivingEntity reflector) {
        try {
            ReflectorDamageSourceMixin copy = (ReflectorDamageSourceMixin) super.clone();

            copy.causingEntity = reflector;
            return (DamageSource) (Object) copy;
        } catch (CloneNotSupportedException impossible) {
            throw new AssertionError("Reflector damage sources must implement Cloneable", impossible);
        }
    }
}
