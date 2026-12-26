package com.tensura_tno.mixin.client;

import io.github.manasmods.tensura.particle.TensuraParticleHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TensuraParticleHelper.class, remap = false)
public abstract class TensuraAuraParticleThreadGuardMixin {
    @Inject(
            method = "addServerAuraParticles(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/core/particles/ParticleOptions;IDF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private static void tensuraTno$skipAuraParticlesOffServerThread(
            LivingEntity entity, ParticleOptions particle, int count, double speed,
            float rangeMultiplier, CallbackInfo ci) {
        if (entity.level() instanceof ServerLevel level && !level.getServer().isSameThread()) {
            ci.cancel();
        }
    }
}
