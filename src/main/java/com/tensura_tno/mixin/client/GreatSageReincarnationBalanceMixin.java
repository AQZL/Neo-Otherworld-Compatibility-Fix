package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.greatsage.GreatSageBirthLedger;
import com.tensura_tno.compat.greatsage.GreatSageBirthRewards;
import dev.dedek.greatsage.GreatSageGameRules;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.ReincarnationGrants", remap = false)
public abstract class GreatSageReincarnationBalanceMixin {
    @Shadow @Final private static Map<AbstractContainerMenu, Integer> WISHES_MADE;

    @Shadow private static void reply(ServerPlayer player, String skill, String intended, String tier) {
        throw new AssertionError();
    }

    @Inject(method = "apply", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$validateBirthPacket(ServerPlayer player, @Coerce Object payload, CallbackInfo ci) {
        if (!(player.containerMenu instanceof ReincarnationMenu menu) || menu.isChangeRaceOnly()
                || !player.isAlive() || player.isSpectator()
                || !player.level().getGameRules().getBoolean(GreatSageGameRules.SAGE_REINCARNATION)) {
            reply(player, "", "", "");
            ci.cancel();
            return;
        }
        var persisted = GreatSageBirthLedger.persisted(player.getPersistentData());
        int oldCount = WISHES_MADE.getOrDefault(player.containerMenu, 0);
        if (!GreatSageBirthLedger.acceptPacket(persisted, oldCount, System.currentTimeMillis())) {
            reply(player, "", "", "");
            ci.cancel();
        }
    }

    @Inject(method = "nextWish", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$claimPersistedWish(ServerPlayer player, CallbackInfoReturnable<Integer> cir) {
        int index = GreatSageBirthLedger.claim(GreatSageBirthLedger.persisted(player.getPersistentData()),
                WISHES_MADE.getOrDefault(player.containerMenu, 0));
        WISHES_MADE.put(player.containerMenu, Math.min(GreatSageBirthLedger.LIMIT, index + 1));
        cir.setReturnValue(index);
    }

    @Inject(method = "folly", at = @At("HEAD"), require = 0)
    private static void tensuraTno$finishFolly(ServerPlayer player, CallbackInfo ci) {
        GreatSageBirthLedger.finish(GreatSageBirthLedger.persisted(player.getPersistentData()));
    }

    @Inject(method = "grantOne", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$checkFinalGift(ServerPlayer player, ManasSkill skill,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (!GreatSageBirthRewards.allowed(player, skill)) cir.setReturnValue(false);
    }

    @Inject(method = "grantOne", at = @At("RETURN"), require = 0)
    private static void tensuraTno$recordUniqueGift(ServerPlayer player, ManasSkill skill,
                                                  CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) GreatSageBirthRewards.recordUnique(player, skill);
    }

    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lio/github/manasmods/tensura/menu/ReincarnationMenu;randomUniqueSkill(Lnet/minecraft/world/entity/player/Player;Z)V"),
            require = 0)
    private static void tensuraTno$guardRandomBirth(Player player, boolean coverEP, Operation<Void> original) {
        GreatSageBirthRewards.withRandomBirth(() -> original.call(player, coverEP));
    }
}
