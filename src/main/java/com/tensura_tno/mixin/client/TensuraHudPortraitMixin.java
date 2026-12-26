package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.renderer.TensuraHudPortrait;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "io.github.manasmods.tensura.handler.client.OverlayHandler", remap = false)
public abstract class TensuraHudPortraitMixin {
    @WrapOperation(method = "renderPlayer(ZZ)V",
            at = @At(value = "INVOKE", target = "Lio/github/manasmods/tensura/util/client/RenderHelper;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;FFFFFFFZLnet/minecraft/world/entity/LivingEntity;)V"),
            require = 0, remap = false)
    private static void tensuraTno$portrait(GuiGraphics gui, float left, float top, float right, float bottom,
                                           float scale, float yaw, float pitch, boolean clip, LivingEntity entity,
                                           Operation<Void> original) {
        TensuraHudPortrait.draw(gui, entity, left, top, right, bottom, scale, yaw, pitch, clip,
                () -> original.call(gui, left, top, right, bottom, scale, yaw, pitch, clip, entity));
    }
}
