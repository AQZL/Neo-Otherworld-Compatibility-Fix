package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.CookeryVitalityOffspring;
import io.github.manasmods.tensura.entity.template.subclass.ILivingPartEntity;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EnergyHelper.class, remap = false)
public abstract class CookeryVitalityEPMixin {
    @Inject(method = "getEPGain(Lnet/minecraft/world/entity/Mob;D)D", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$skipOffspringReward(Mob target, double ep, CallbackInfoReturnable<Double> cir) {
        if (CookeryVitalityOffspring.isMarked(ILivingPartEntity.checkForHead(target))) {
            cir.setReturnValue(0.0D);
        }
    }

    @Inject(method = "drainEnergy", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$skipOffspringEPDrain(LivingEntity source, Entity attacker, double amount,
            boolean percentage, EnergyHelper.DrainType drain, EnergyHelper.GainType gain,
            CallbackInfoReturnable<Boolean> cir) {
        if ((gain == EnergyHelper.GainType.MAX || drain == EnergyHelper.DrainType.MAX_EP
                || drain == EnergyHelper.DrainType.MAX_AURA || drain == EnergyHelper.DrainType.MAX_MAGICULE)
                && CookeryVitalityOffspring.isMarked(ILivingPartEntity.checkForHead(source))) {
            cir.setReturnValue(false);
        }
    }
}
