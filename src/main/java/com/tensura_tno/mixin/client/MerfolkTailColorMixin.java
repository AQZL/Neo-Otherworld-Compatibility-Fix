package com.tensura_tno.mixin.client;

import com.tensura_tno.race.MerfolkTailColor;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.impl.RaceStorage;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RaceStorage.class, remap = false)
public abstract class MerfolkTailColorMixin {
    @Shadow protected abstract LivingEntity getOwner();

    @Inject(method = "setRace(Lio/github/manasmods/manascore/race/api/ManasRaceInstance;ZZLnet/minecraft/network/chat/MutableComponent;)Z",
            at = @At("RETURN"))
    private void tensuraTno$colorMerfolk(ManasRaceInstance race, boolean evolution, boolean teleport,
                                         MutableComponent message, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && getOwner() instanceof ServerPlayer player) {
            MerfolkTailColor.ensureColor(player, race, evolution);
        }
    }
}
