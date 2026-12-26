package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tensura_tno.compat.greatsage.GreatSageBirthLedger;
import com.tensura_tno.compat.greatsage.GreatSageBirthRewards;
import com.tensura_tno.compat.greatsage.GreatSageBirthSettlement;
import dev.dedek.greatsage.GreatSageGameRules;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = ReincarnationMenu.class, remap = false)
public abstract class ReincarnationGreatSageBirthGuardMixin {
    @WrapMethod(method = "clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z", remap = false, require = 0)
    private boolean tensuraTno$settleAfterRaceChange(Player player, int id, Operation<Boolean> original) {
        ReincarnationMenu menu = (ReincarnationMenu) (Object) this;
        if (!(player instanceof ServerPlayer) || (id != -1 && id != -2) || menu.isChangeRaceOnly()
                || !player.level().getGameRules().getBoolean(GreatSageGameRules.SAGE_REINCARNATION)
                || player.level().getGameRules().getBoolean(TensuraGameRules.NO_UNIQUE_START)) {
            return original.call(player, id);
        }
        return GreatSageBirthSettlement.submit(player, menu, () -> original.call(player, id));
    }

    @Inject(method = "getReincarnationSkills", at = @At("RETURN"), cancellable = true, require = 0)
    private static void tensuraTno$filterRandomGifts(List<ManasSkill> pool, ServerLevel level,
                                                   boolean ignoreGameRule, Player roller,
                                                   CallbackInfoReturnable<List<ManasSkill>> cir) {
        if (GreatSageBirthRewards.randomBirthActive() && roller instanceof ServerPlayer player) {
            cir.setReturnValue(cir.getReturnValue().stream()
                    .filter(skill -> GreatSageBirthRewards.allowed(player, skill)).toList());
        }
    }

    @Inject(method = "grantedUniqueSkill", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$checkLockedRandomGift(Player player, ServerLevel level, ManasSkill skill,
                                                       boolean coverEP, CallbackInfoReturnable<Boolean> cir) {
        if (GreatSageBirthRewards.randomBirthActive()
                && (!(player instanceof ServerPlayer serverPlayer)
                    || !GreatSageBirthRewards.allowed(serverPlayer, skill))) cir.setReturnValue(false);
    }

    @Inject(method = "randomUniqueSkill", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 1, remap = true),
            cancellable = true, require = 0)
    private static void tensuraTno$stopWhenFilteredPoolIsExhausted(Player player, boolean coverEP,
                                                                CallbackInfo ci,
                                                                @Local(ordinal = 0) List<ManasSkill> collection) {
        if (GreatSageBirthRewards.randomBirthActive() && collection.isEmpty()) ci.cancel();
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"), require = 0)
    private void tensuraTno$closeBirthAllowance(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (!player.level().isClientSide() && (id == -1 || id == -2) && cir.getReturnValueZ()
                && !((ReincarnationMenu) (Object) this).isChangeRaceOnly()) {
            GreatSageBirthLedger.finish(GreatSageBirthLedger.persisted(player.getPersistentData()));
        }
    }
}
