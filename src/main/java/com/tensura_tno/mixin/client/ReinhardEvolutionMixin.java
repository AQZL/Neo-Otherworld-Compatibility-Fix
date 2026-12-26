package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tensura_tno.compat.stextras.SkillLockEligibility;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import org.crypticdev.stextras.storage.STExtarsStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.tensurablade.skill.ReinhardEvolution", remap = false)
public abstract class ReinhardEvolutionMixin {
    @ModifyExpressionValue(method = "evolve(Lnet/minecraft/server/level/ServerPlayer;)Z",
            at = @At(value = "INVOKE",
                    target = "Ldev/tensurablade/skill/ReinhardEvolution;qualified(Lnet/minecraft/world/entity/LivingEntity;)Z"),
            remap = false, require = 0)
    private static boolean tensuraTno$requireRemovableBlessingBearer(boolean qualified, ServerPlayer player) {
        return qualified && (!ModList.get().isLoaded("stextras")
                || !STExtarsStorage.Player.isSkillLocked(player, SkillLockEligibility.BLESSING_BEARER));
    }
}
