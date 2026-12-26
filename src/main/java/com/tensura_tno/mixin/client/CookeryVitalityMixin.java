package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.CookeryVitalityOffspring;
import io.github.manasmods.tensura.registry.entity.MonsterEntityTypes;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopecookery.event.effect.VitalityEvent", remap = false)
public abstract class CookeryVitalityMixin {
    @Inject(method = "onLivingDeath", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$skipColossusOffspring(LivingDeathEvent event, CallbackInfo ci) {
        if (event.getEntity().getType() == MonsterEntityTypes.ELEMENTAL_COLOSSUS.get()) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "onLivingDeath", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), index = 0)
    private static Entity tensuraTno$markVitalityOffspring(Entity offspring) {
        CookeryVitalityOffspring.mark(offspring);
        return offspring;
    }
}
