package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.extra.BodyDoubleSkill;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(value = BodyDoubleSkill.class, remap = false)
public abstract class BodyDoubleCloneSkillMixin {
    @WrapOperation(
            method = {"onSubordinateDeath", "onPressed"},
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Lio/github/manasmods/tensura/entity/human/CloneEntity;getSkill()Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;")),
            at = @At(value = "INVOKE",
                    target = "Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;getSkill()Lio/github/manasmods/manascore/skill/api/ManasSkill;",
                    ordinal = 0),
            require = 0)
    private @Nullable ManasSkill tensuraTno$getCloneSourceSkill(@Nullable ManasSkillInstance source,
                                                               Operation<ManasSkill> original) {
        return source == null ? null : original.call(source);
    }
}
