package com.tensura_tno.mixin.client;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDuplicateDeathMixin {
    @Shadow protected boolean dead;

    @Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$skipCompletedDeath(DamageSource source, CallbackInfo ci) {
        if (this.dead || ((LivingEntity) (Object) this).isRemoved()) {
            ci.cancel();
        }
    }
}
