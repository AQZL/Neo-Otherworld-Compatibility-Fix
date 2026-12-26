package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.GreatSageBlockedSkills;
import com.tensura_tno.client.compat.GreatSageEp1BirthFilter;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.Ep1Birth", remap = false)
public abstract class GreatSageEp1BirthBlockedSkillsMixin {
    @Shadow @Final private List<?> beats;

    @Inject(method = "<init>()V", at = @At("RETURN"), require = 0)
    private void tensuraTno$filterBlockedAcquisitionScenes(CallbackInfo ci) {
        Set<String> blocked = GreatSageBlockedSkills.snapshot();
        if (blocked.isEmpty()) return;
        if (!GreatSageEp1BirthFilter.matchesScript(beats)) {
            LoggerFactory.getLogger("tensura_tno").warn("Unrecognized GreatSage birth script; cannot apply skill scene filters");
            return;
        }
        GreatSageEp1BirthFilter.filter(beats, blocked);
    }
}
