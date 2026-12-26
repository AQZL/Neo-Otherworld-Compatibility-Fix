package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageAnalysisCycle;
import dev.dedek.greatsage.client.AnalysisClient;
import net.minecraft.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.AnalysisClient", remap = false)
public abstract class GreatSageAnalysisTimingMixin {
    @Shadow(remap = false) private static int budget;
    @Shadow(remap = false) private static long receivedAt;

    @Inject(method = "drift(Ldev/dedek/greatsage/client/AnalysisClient$Slot;)F",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$normalizedDrift(AnalysisClient.Slot slot, CallbackInfoReturnable<Float> cir) {
        double ticks = Math.clamp((Util.getMillis() - receivedAt) / 50.0, 0, 24);
        cir.setReturnValue((float) (ticks * GreatSageAnalysisCycle.rate(slot.share(), budget)));
    }

    @Inject(method = "secondsLeft(Ldev/dedek/greatsage/client/AnalysisClient$Slot;)I",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$normalizedEta(AnalysisClient.Slot slot, CallbackInfoReturnable<Integer> cir) {
        double rate = GreatSageAnalysisCycle.rate(slot.share(), budget);
        double drift = Math.clamp((Util.getMillis() - receivedAt) / 50.0, 0, 24) * rate;
        cir.setReturnValue(rate <= 0 ? Integer.MAX_VALUE
                : (int) Math.min(Integer.MAX_VALUE, Math.ceil(Math.max(0, slot.ticksLeft() - drift) / rate / 20)));
    }
}
