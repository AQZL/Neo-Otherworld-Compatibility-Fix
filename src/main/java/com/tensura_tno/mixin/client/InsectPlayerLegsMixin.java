package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.client.race.AntAccessoryLayer;
import com.tensura_tno.client.race.BeeAccessoryLayer;
import com.tensura_tno.client.race.CentipedeAccessoryLayer;
import com.tensura_tno.client.race.InsectAccessoryLayer;
import com.tensura_tno.client.race.InsectLimbLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class InsectPlayerLegsMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER))
    private void tensuraTno$drawInsectLimbs(LivingEntity entity, float yaw, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        if ((Object) this instanceof PlayerRenderer renderer && entity instanceof AbstractClientPlayer player) {
            InsectLimbLayer.renderPlayer(player, renderer.getModel(), pose, buffers, light, partial);
        }
    }

    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void tensuraTno$renderInsectSkin(EntityModel<?> model, PoseStack pose, VertexConsumer vertices,
            int light, int overlay, int color, Operation<Void> original, @Local(argsOnly = true) LivingEntity entity) {
        if (!((Object) this instanceof PlayerRenderer) || !(model instanceof PlayerModel<?> skin)
                || !(entity instanceof AbstractClientPlayer player)) {
            original.call(model, pose, vertices, light, overlay, color);
            return;
        }
        boolean full = InsectLimbLayer.appliesTo(player);
        if (!full && !AntAccessoryLayer.appliesTo(player) && !BeeAccessoryLayer.appliesTo(player)
                && !CentipedeAccessoryLayer.appliesTo(player)) {
            original.call(model, pose, vertices, light, overlay, color);
            return;
        }
        boolean leftArm = skin.leftArm.skipDraw, rightArm = skin.rightArm.skipDraw;
        boolean leftSleeve = skin.leftSleeve.skipDraw, rightSleeve = skin.rightSleeve.skipDraw;
        boolean left = skin.leftLeg.skipDraw, right = skin.rightLeg.skipDraw;
        boolean leftPants = skin.leftPants.skipDraw, rightPants = skin.rightPants.skipDraw;
        try {
            skin.leftLeg.skipDraw = skin.rightLeg.skipDraw = skin.leftPants.skipDraw = skin.rightPants.skipDraw = true;
            if (full) skin.leftArm.skipDraw = skin.rightArm.skipDraw = skin.leftSleeve.skipDraw = skin.rightSleeve.skipDraw = true;
            original.call(model, pose, vertices, light, overlay, color);
        } finally {
            skin.leftArm.skipDraw = leftArm;
            skin.rightArm.skipDraw = rightArm;
            skin.leftSleeve.skipDraw = leftSleeve;
            skin.rightSleeve.skipDraw = rightSleeve;
            skin.leftLeg.skipDraw = left;
            skin.rightLeg.skipDraw = right;
            skin.leftPants.skipDraw = leftPants;
            skin.rightPants.skipDraw = rightPants;
        }
        if (!full) InsectAccessoryLayer.renderThighs(skin, pose, vertices, light, overlay, color);
    }
}
