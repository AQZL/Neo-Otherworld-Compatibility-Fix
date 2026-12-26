package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageBirthLedger;
import io.github.manasmods.tensura.item.misc.ResetScrollItem;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ResetScrollItem.class, remap = false)
public abstract class ResetScrollGreatSageLedgerMixin {
    @Inject(method = "resetEverything", at = @At("HEAD"), require = 0)
    private static void tensuraTno$startNewBirthAllowance(ServerPlayer player, CallbackInfo ci) {
        if (player.getServer() != null) {
            GreatSageBirthLedger.resetCharacter(GreatSageBirthLedger.persisted(player.getPersistentData()));
        }
    }
}
