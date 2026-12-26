package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.client.compat.GreatSageHudDepth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.VoiceHud", remap = false)
public abstract class GreatSageVoiceHudDepthMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/gui/GuiGraphics;)V", require = 0)
    private static void tensuraTno$renderVoiceAboveMinimap(GuiGraphics graphics, Operation<Void> original) {
        if (!ModList.get().isLoaded("xaerominimap")) {
            original.call(graphics);
            return;
        }
        GreatSageHudDepth.renderAboveHud(graphics.pose(), Minecraft.getInstance().gui.getLayerCount(),
                graphics::flush, () -> original.call(graphics));
    }
}
