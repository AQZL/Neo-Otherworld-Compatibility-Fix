package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.client.race.WightRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class WightPlayerRenderMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void tensuraTno$renderWight(EntityModel<?> model, PoseStack pose, VertexConsumer vertices,
            int light, int overlay, int color, Operation<Void> original,
            @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) MultiBufferSource buffers,
            @Local RenderType type) {
        if ((Object) this instanceof PlayerRenderer && model instanceof PlayerModel<?> skin
                && entity instanceof AbstractClientPlayer player && WightRenderer.appliesTo(player)) {
            WightRenderer.render(player, skin, pose, vertices, buffers, type, light, overlay, color);
        } else {
            original.call(model, pose, vertices, light, overlay, color);
        }
    }
}
