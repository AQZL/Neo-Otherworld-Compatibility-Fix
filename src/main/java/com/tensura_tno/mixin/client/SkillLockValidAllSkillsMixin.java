package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.stextras.SkillLockEligibility;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.crypticdev.stextras.storage.STExtarsStorage$Player", remap = false)
public class SkillLockValidAllSkillsMixin {
    @Unique
    private static final Set<ResourceLocation> TNO$NON_LOCKABLE_SKILLS = Set.of(
            ResourceLocation.parse("tensura_tno:spirit_summon"),
            ResourceLocation.parse("tensura_tno:contract_little_fox"),
            SkillLockEligibility.BLESSING_BEARER
    );

    @Inject(method = "isSkillValid", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tno$makeAllSkillsValid(ResourceLocation skill, CallbackInfoReturnable<Boolean> cir) {
        if (skill != null) {
            cir.setReturnValue(!TNO$NON_LOCKABLE_SKILLS.contains(skill) && !SkillLockEligibility.isUltimateSkill(skill));
        }
    }
}
