package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.FtbMapColors;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = {"dev.ftb.mods.ftbchunks.client.map.BiomeBlendMode",
        "dev.ftb.mods.ftbchunks.client.map.color.ColorUtils"}, remap = false)
public abstract class FTBChunksMapColorMixin {
    @Redirect(method = "doBlending([[III)Ldev/ftb/mods/ftblibrary/icon/Color4I;", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/icon/Color4I;rgb(III)Ldev/ftb/mods/ftblibrary/icon/Color4I;"))
    private Color4I tensuraTno$blendColor(int red, int green, int blue) {
        return FtbMapColors.current().rgb(red, green, blue);
    }

    @Redirect(method = "addBrightness(Ldev/ftb/mods/ftblibrary/icon/Color4I;F)Ldev/ftb/mods/ftblibrary/icon/Color4I;",
            require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/icon/Color4I;rgb(III)Ldev/ftb/mods/ftblibrary/icon/Color4I;"))
    private static Color4I tensuraTno$litColor(int red, int green, int blue) {
        return FtbMapColors.current().rgb(red, green, blue);
    }
}
