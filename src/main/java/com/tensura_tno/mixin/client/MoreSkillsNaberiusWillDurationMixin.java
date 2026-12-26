package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.ability.skill.shades.NaberiusSkill", remap = false)
public abstract class MoreSkillsNaberiusWillDurationMixin {
    @ModifyExpressionValue(method = "onTick(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;)V",
            slice = @Slice(
                    from = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                            target = "Lcom/github/wal_bos/moreskills/registry/effect/ModMobEffects;NABERIUS_WILL:Ldev/architectury/registry/registries/RegistrySupplier;"),
                    to = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                            target = "Lcom/github/wal_bos/moreskills/registry/effect/ModMobEffects;NABERIUS_VISION:Ldev/architectury/registry/registries/RegistrySupplier;")),
            at = @At(value = "INVOKE",
                    target = "Ljava/lang/Integer;intValue()I"),
            remap = false, require = 1, allow = 1)
    private static int tensuraTno$keepWillAliveUntilRefresh(int configuredDuration) {
        return configuredDuration == -1 ? -1 : Math.max(configuredDuration, 120);
    }
}
