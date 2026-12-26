package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.greatsage.GreatSageBirthRewards;
import com.tensura_tno.compat.greatsage.GreatSageBirthSettlement;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.UniqueDebt", remap = false)
public abstract class GreatSageUniqueDebtBalanceMixin {
    @WrapMethod(method = "onClose", remap = false, require = 0)
    private static void tensuraTno$deferUntilRaceIsReady(PlayerContainerEvent.Close event, Operation<Void> original) {
        if (!GreatSageBirthSettlement.defer(event.getEntity(), event.getContainer(), () -> original.call(event))) {
            original.call(event);
        }
    }

    @WrapOperation(method = "onClose", at = @At(value = "INVOKE",
            target = "Lio/github/manasmods/tensura/menu/ReincarnationMenu;grantUniqueSkill(Lnet/minecraft/world/entity/player/Player;)V"),
            require = 0)
    private static void tensuraTno$guardDeferredBirth(Player player, Operation<Void> original) {
        GreatSageBirthRewards.withRandomBirth(() -> original.call(player));
    }
}
