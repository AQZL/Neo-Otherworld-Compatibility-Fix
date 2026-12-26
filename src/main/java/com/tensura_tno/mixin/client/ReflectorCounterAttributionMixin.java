package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tensura_tno.compat.skill.ReflectorCounterGuard;
import com.tensura_tno.compat.skill.ReflectorDamageSource;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "io.github.manasmods.tensura.ability.skill.unique.ReflectorSkill", remap = false)
public abstract class ReflectorCounterAttributionMixin {
    @Inject(method = "onBeingDamaged", at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$stopCounterReentry(ManasSkillInstance instance, LivingEntity entity,
                                             DamageSource source, float amount,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (ReflectorCounterGuard.isCountering(entity)) {
            cir.setReturnValue(true);
        }
    }

    @WrapOperation(
            method = "onBeingDamaged",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;"
                    + "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            require = 1)
    private boolean tensuraTno$attributeCounter(Entity attacker, DamageSource source, float amount,
                                                Operation<Boolean> original,
                                                @Local(argsOnly = true) LivingEntity reflector) {
        DamageSource reflected = ((ReflectorDamageSource) source).tensuraTno$copyForCounter(reflector);
        return ReflectorCounterGuard.duringCounter(reflector,
                () -> original.call(attacker, reflected, amount));
    }
}
