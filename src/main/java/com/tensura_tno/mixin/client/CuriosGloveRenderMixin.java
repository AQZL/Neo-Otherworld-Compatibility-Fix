package com.tensura_tno.mixin.client;

import com.tensura_tno.client.race.RaceCurioVisibility;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "it.hurts.sskirillss.relics.client.handlers.HandRenderHandler",
        "com.github.L_Ender.cataclysm.client.event.ClientEvent",
        "com.mongoose.royalvariations.client.events.ClientEvents"
}, remap = false)
abstract class CuriosGloveRenderMixin {
    @Inject(method = {
            "onRenderHand(Lnet/neoforged/neoforge/client/event/RenderArmEvent;)V",
            "onRenderArm(Lnet/neoforged/neoforge/client/event/RenderArmEvent;)V",
            "renderGlove(Lnet/neoforged/neoforge/client/event/RenderArmEvent;)V"
    }, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void tensuraTno$skipGlove(RenderArmEvent event, CallbackInfo ci) {
        if (RaceCurioVisibility.shouldHide(event.getPlayer())) ci.cancel();
    }
}
