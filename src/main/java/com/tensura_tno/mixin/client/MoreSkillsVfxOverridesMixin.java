package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.MoreSkillsVfxFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.client.fx.ClientVfxLocalOverrides", remap = false)
public abstract class MoreSkillsVfxOverridesMixin {
    @Inject(method = {"setAll(Ljava/lang/Boolean;)V", "setEffect(Ljava/lang/String;Ljava/lang/Boolean;)V"},
            at = @At("RETURN"), remap = false, require = 0)
    private static void tensuraTno$settingsChanged(CallbackInfo ci) {
        MoreSkillsVfxFrame.invalidate();
    }
}
