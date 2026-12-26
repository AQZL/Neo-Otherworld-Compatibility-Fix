package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.CookeryVitalityOffspring;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Mob.class)
public abstract class CookeryVitalityConversionMixin {
    @ModifyArg(method = "convertTo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), index = 0)
    private Entity tensuraTno$copyVitalityOrigin(Entity replacement) {
        CookeryVitalityOffspring.copyOrigin((Mob) (Object) this, replacement);
        return replacement;
    }
}
