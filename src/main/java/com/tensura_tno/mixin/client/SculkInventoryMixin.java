package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.race.SculkRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({InventoryScreen.class, CreativeModeInventoryScreen.class})
public abstract class SculkInventoryMixin {
    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V"))
    private void tno$fitSculk(GuiGraphics graphics, int x1, int y1, int x2, int y2, int scale,
                              float yOffset, float mouseX, float mouseY, LivingEntity entity, Operation<Void> draw) {
        if (entity instanceof Player player) scale = SculkRenderer.inventoryScale(player, x2 - x1, scale);
        draw.call(graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, entity);
    }
}
