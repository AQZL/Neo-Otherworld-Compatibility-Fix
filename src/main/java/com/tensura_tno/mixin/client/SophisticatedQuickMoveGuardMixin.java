package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.SophisticatedTransferGuard;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase", remap = false)
public abstract class SophisticatedQuickMoveGuardMixin {
    @Inject(method = "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void tensuraTno$validateQuickMoveSource(Player player, int slotId,
                                                   CallbackInfoReturnable<ItemStack> cir) {
        if (!SophisticatedTransferGuard.canUseMenu((StorageContainerMenuBase<?>) (Object) this, player)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
