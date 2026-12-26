package com.tensura_tno.mixin.client;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.resist.ColdNullification;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ColdNullification.class)
public abstract class IceAndFireColdNullificationCompatMixin {
    @Inject(method = "getImmuneEffects(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private void tno$includeIceAndFireFrozen(ManasSkillInstance instance, LivingEntity entity,
            CallbackInfoReturnable<List<Holder<MobEffect>>> cir) {
        Holder<MobEffect> frozen = BuiltInRegistries.MOB_EFFECT
                .getHolder(ResourceLocation.fromNamespaceAndPath("iceandfire", "frozen"))
                .orElse(null);
        if (frozen == null || cir.getReturnValue().contains(frozen)) {
            return;
        }
        List<Holder<MobEffect>> effects = new ArrayList<>(cir.getReturnValue());
        effects.add(frozen);
        cir.setReturnValue(effects);
    }
}
