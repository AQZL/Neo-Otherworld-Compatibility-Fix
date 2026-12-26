package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.LabyrinthGameModeGuard;
import io.github.manasmods.tensura.block.LabyrinthPortal;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LabyrinthPortal.class)
public abstract class LabyrinthPortalGameModeMixin {
    @WrapOperation(
            method = "switchGameMode",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setGameMode(Lnet/minecraft/world/level/GameType;)Z"),
            remap = false,
            require = 1
    )
    private static boolean tensuraTno$trackLabyrinthMode(ServerPlayer player, GameType mode,
            Operation<Boolean> original, LivingEntity entity, boolean leavingLabyrinth) {
        if (leavingLabyrinth) return false;
        return LabyrinthGameModeGuard.enter(player, mode, () -> original.call(player, mode));
    }
}
