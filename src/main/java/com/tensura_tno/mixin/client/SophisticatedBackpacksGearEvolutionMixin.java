package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.tensura_tno.compat.SophisticatedBackpacksCompat;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.manasmods.tensura.handler.DeathHandler", remap = false)
public abstract class SophisticatedBackpacksGearEvolutionMixin {
    @Inject(method = "gearGetEP(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;D)V",
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lio/github/manasmods/tensura/handler/GearHandler;initiateGearEvolution(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)V"),
            cancellable = true, remap = false, require = 1)
    private static void tensuraTno$finishBackpackEvolution(LivingEntity entity, EquipmentSlot slot, double totalEP,
                                                         CallbackInfo ci, @Local(ordinal = 0) ItemStack source,
                                                         @Local(ordinal = 1) ItemStack result) {
        if (!SophisticatedBackpacksCompat.finishEvolution(entity.level(), source, result)) {
            ci.cancel();
        }
    }
}
