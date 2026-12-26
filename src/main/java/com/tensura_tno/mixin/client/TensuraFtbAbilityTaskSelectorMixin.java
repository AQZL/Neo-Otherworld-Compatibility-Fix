package com.tensura_tno.mixin.client;

import com.tensura_tno.client.ftb.SkillSelectionConfig;
import com.tensura_tno.client.ftb.AcquisitionStatusConfig;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.manasmods.tensura_ftb.tasks.AbilityTask", remap = false)
public abstract class TensuraFtbAbilityTaskSelectorMixin {
    @Inject(method = "fillConfigGroup", at = @At("TAIL"), remap = false)
    private void tensuraTno$selectSkill(ConfigGroup config, CallbackInfo ci) {
        SkillSelectionConfig.replaceAbilityOption(config);
        AcquisitionStatusConfig.replaceStatusOption(config);
    }
}
