package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.event.RimuruModeReincarnationHandler;
import com.tensura_tno.network.RimuruModePackets;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ReincarnationMenu.class, remap = false)
public abstract class ReincarnationMenuRimuruModeMixin {
    @WrapOperation(method = "clickMenuButton", at = @At(value = "INVOKE",
            target = "Lio/github/manasmods/tensura/menu/ReincarnationMenu;setRace(Lnet/minecraft/world/entity/player/Player;Lio/github/manasmods/manascore/race/api/ManasRace;ZZ)V"))
    private void tensuraTno$applyConfirmedRimuruMode(Player player, ManasRace race, boolean resetEP,
                                                   boolean grantUnique, Operation<Void> original) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            original.call(player, race, resetEP, grantUnique);
            return;
        }

        boolean requested = player.getPersistentData().getBoolean(RimuruModePackets.NBT_PENDING_RIMURU_MODE);

        player.getPersistentData().remove(RimuruModePackets.NBT_PENDING_RIMURU_MODE);
        ManasRaceInstance previousRace = requested ? RaceAPI.getRaceFrom(player).getRace().orElse(null) : null;
        original.call(player, race, resetEP, grantUnique);

        if (requested && !((ReincarnationMenu) (Object) this).isChangeRaceOnly()) {
            RimuruModeReincarnationHandler.completeReincarnation(serverPlayer, race, previousRace);
        }
    }
}
