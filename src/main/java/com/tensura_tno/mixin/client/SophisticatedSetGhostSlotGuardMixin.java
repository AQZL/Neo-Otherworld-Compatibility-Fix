package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.SophisticatedTransferGuard;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.SetGhostSlotPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.SetGhostSlotPayload", remap = false)
public abstract class SophisticatedSetGhostSlotGuardMixin {
    @Inject(method = "handlePayload(Lnet/p3pp3rf1y/sophisticatedcore/compat/recipeviewers/common/SetGhostSlotPayload;Lnet/neoforged/neoforge/network/handling/IPayloadContext;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void tensuraTno$validateGhostWrite(SetGhostSlotPayload payload, IPayloadContext context, CallbackInfo ci) {
        Player player = context.player();
        if (player == null || !(player.containerMenu instanceof StorageContainerMenuBase<?> menu)
                || !SophisticatedTransferGuard.canUseMenu(menu, player)) {
            ci.cancel();
        }
    }
}
