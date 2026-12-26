package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.LabyrinthGameModeGuard;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class LabyrinthLoginGameModeMixin {
    @Inject(
            method = "placeNewPlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V", ordinal = 0, shift = At.Shift.AFTER),
            require = 1
    )
    private void tensuraTno$restoreBeforeLoginRules(Connection connection, ServerPlayer player,
            CommonListenerCookie cookie, CallbackInfo ci) {
        if (((PlayerList) (Object) this).getServer().getForcedGameType() != null) {
            LabyrinthGameModeGuard.onModeChange(player);
        } else {
            LabyrinthGameModeGuard.restoreOutsideLabyrinth(player);
        }
    }
}
