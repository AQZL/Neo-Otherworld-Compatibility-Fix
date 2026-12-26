package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tensura_tno.client.localization.GreatSageSceneLocalization;
import com.tensura_tno.client.localization.GreatSageBirthBeatText;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.Ep1Birth$Beat", remap = false)
public abstract class GreatSageBirthBeatLocalizationMixin implements GreatSageBirthBeatText {
    @Shadow @Final private String a;

    @Override @Unique
    public String tensura_tno$originalTitle() {
        return a;
    }

    @ModifyReturnValue(method = {"a", "b"}, at = @At("RETURN"), require = 0)
    private String tensura_tno$localizeScript(String original) {
        return GreatSageSceneLocalization.beat(original);
    }
}
