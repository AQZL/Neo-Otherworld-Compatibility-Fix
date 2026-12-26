package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.client.race.InsectLimbLayer;
import com.tensura_tno.client.race.WightRenderer;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandLayer.class)
abstract class WightItemInHandMixin {
    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/ArmedModel;translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void tensuraTno$grip(ArmedModel model, HumanoidArm side, PoseStack pose, Operation<Void> original,
                                 @Local(argsOnly = true) LivingEntity entity) {
        if (entity instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> skin) {
            if (InsectLimbLayer.translateToGrip(player, side, pose)) return;
            model = WightRenderer.handModel(player, skin, side);
        }
        original.call(model, side, pose);
    }
}
