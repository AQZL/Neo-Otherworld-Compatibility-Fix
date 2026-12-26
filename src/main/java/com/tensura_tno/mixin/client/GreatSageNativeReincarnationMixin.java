package com.tensura_tno.mixin.client;

import com.tensura_tno.TensuraTNOCompatConfig;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.GreatSageClient", remap = false)
public abstract class GreatSageNativeReincarnationMixin {
    @Inject(method = "onScreenOpening(Lnet/neoforged/neoforge/client/event/ScreenEvent$Opening;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$keepNativeRaceScreen(ScreenEvent.Opening event, CallbackInfo ci) {
        if (TensuraTNOCompatConfig.isTensuraReincarnationScreenEnabled()) ci.cancel();
    }

    @Inject(method = "claimReincarnation()V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$keepNativeRaceScreenAfterSync(CallbackInfo ci) {
        if (TensuraTNOCompatConfig.isTensuraReincarnationScreenEnabled()) ci.cancel();
    }
}
