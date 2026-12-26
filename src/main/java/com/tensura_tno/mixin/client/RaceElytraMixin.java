package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tensura_tno.client.race.BeeAccessoryLayer;
import com.tensura_tno.client.race.InsectLimbLayer;
import com.tensura_tno.client.race.HarpyRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ElytraLayer.class)
abstract class RaceElytraMixin {
    @ModifyReturnValue(method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean tensuraTno$avoidOverlappingWings(boolean visible, ItemStack stack, LivingEntity entity) {
        if (!visible || !(entity instanceof AbstractClientPlayer player)) return visible;
        return !HarpyRenderer.appliesTo(player) && !BeeAccessoryLayer.replacesElytra(player)
                && !InsectLimbLayer.replacesElytra(player);
    }
}
