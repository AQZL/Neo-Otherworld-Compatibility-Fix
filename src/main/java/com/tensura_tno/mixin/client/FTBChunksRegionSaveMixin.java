package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tensura_tno.client.compat.FtbRegionSnapshot;
import java.awt.image.BufferedImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.map.MapRegionData", remap = false)
public abstract class FTBChunksRegionSaveMixin {
    @Unique
    private static FtbRegionSnapshot tensuraTno$snapshot(LocalRef<FtbRegionSnapshot> ref) {
        if (ref.get() == null) ref.set(FtbRegionSnapshot.borrow());
        return ref.get();
    }

    @Redirect(method = "write()V", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ljava/util/Arrays;copyOf([SI)[S"))
    private short[] tensuraTno$copyHeights(short[] data, int length,
            @Share("snapshot") LocalRef<FtbRegionSnapshot> ref) {
        return tensuraTno$snapshot(ref).copy(data, length);
    }

    @Redirect(method = "write()V", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ljava/util/Arrays;copyOf([II)[I"))
    private int[] tensuraTno$copyColors(int[] data, int length,
            @Share("snapshot") LocalRef<FtbRegionSnapshot> ref) {
        return tensuraTno$snapshot(ref).copy(data, length);
    }

    @ModifyArg(method = "write()V", index = 0, require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ljava/util/concurrent/ExecutorService;execute(Ljava/lang/Runnable;)V"))
    private Runnable tensuraTno$releaseAfterWrite(Runnable writer,
            @Share("snapshot") LocalRef<FtbRegionSnapshot> ref) {
        FtbRegionSnapshot snapshot = ref.get();
        if (snapshot == null) return writer;
        ref.set(null);
        return snapshot.releaseAfter(writer);
    }

    @Redirect(method = "lambda$write$0([S[S[I[I[ILjava/util/Collection;)V", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ljava/awt/image/BufferedImage;setRGB(III)V"))
    private void tensuraTno$writePixel(BufferedImage image, int x, int y, int rgb,
            @Share("pixel") LocalRef<int[]> pixel) {
        if (image.getClass() != BufferedImage.class || (image.getType() != BufferedImage.TYPE_INT_ARGB
                && image.getType() != BufferedImage.TYPE_INT_RGB)) {
            image.setRGB(x, y, rgb);
            return;
        }

        if (pixel.get() == null) pixel.set(new int[1]);
        image.getRaster().setDataElements(x, y, image.getColorModel().getDataElements(rgb, pixel.get()));
    }
}
