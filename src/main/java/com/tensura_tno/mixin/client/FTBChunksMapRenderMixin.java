package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tensura_tno.client.compat.FtbMapColors;
import com.tensura_tno.client.compat.FtbRegionSnapshot;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.map.RenderMapImageTask", remap = false)
public abstract class FTBChunksMapRenderMixin {
    @WrapMethod(method = "runMapTask()V", remap = false, require = 0)
    private void tensuraTno$scopeMapBuffers(Operation<Void> original) {
        FtbMapColors colors = FtbMapColors.current();
        colors.beginRender();
        try {
            original.call();
        } finally {
            colors.endRender();
        }
        if (!RenderSystem.isOnRenderThread()) FtbRegionSnapshot.prepareOne();
    }

    @Redirect(method = "runMapTask()V", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/icon/Color4I;withAlpha(I)Ldev/ftb/mods/ftblibrary/icon/Color4I;"))
    private Color4I tensuraTno$alpha(Color4I source, int alpha) {
        return FtbMapColors.withAlpha(source, alpha);
    }

    @Redirect(method = "runMapTask()V", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/icon/Color4I;withTint(Ldev/ftb/mods/ftblibrary/icon/Color4I;)Ldev/ftb/mods/ftblibrary/icon/Color4I;"))
    private Color4I tensuraTno$tint(Color4I base, Color4I tint) {
        return FtbMapColors.current().withTint(base, tint);
    }
}
