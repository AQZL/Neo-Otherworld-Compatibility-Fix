package com.tensura_tno.mixin.client;

import com.tensura_tno.client.race.RaceCurioVisibility;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "it.hurts.sskirillss.relics.client.handlers.ArmorRenderHandler", remap = false)
abstract class RelicsBootRenderMixin {
    @Inject(method = "handlePreRenderPlayerHigh",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getInventory()Lnet/minecraft/world/entity/player/Inventory;"),
            cancellable = true, require = 0, remap = false)
    private static void tensuraTno$keepBootArmor(RenderPlayerEvent.Pre event, CallbackInfo ci) {
        if (RaceCurioVisibility.shouldHide(event.getEntity())) ci.cancel();
    }
}
