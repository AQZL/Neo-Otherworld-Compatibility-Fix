package com.tensura_tno.client.race;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.MerfolkTailColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;

import java.awt.Color;
import java.io.IOException;

final class MerfolkTailTexture extends SimpleTexture {
    static final ResourceLocation BASE = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID,
            "textures/entity/player_merfolk_tail.png");
    private static final ResourceLocation[] VARIANTS = new ResourceLocation[MerfolkTailColor.COUNT];
    private final int index;

    private MerfolkTailTexture(int index) {
        super(BASE);
        this.index = index;
    }

    static ResourceLocation resolve(int index) {
        if (index <= 0 || index >= VARIANTS.length) return BASE;
        if (VARIANTS[index] == null) {
            ResourceLocation id = BASE.withPath("dynamic/merfolk/tail_" + index + ".png");
            Minecraft.getInstance().getTextureManager().register(id, new MerfolkTailTexture(index));
            VARIANTS[index] = id;
        }
        return VARIANTS[index];
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager resources) {
        TextureImage result = super.getTextureImage(resources);
        try {
            var image = result.getImage();
            float[] hsb = new float[3];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    image.setPixelRGBA(x, y, shiftHue(pixel, index, hsb));
                }
            }
        } catch (IOException error) {
            result.close();
            return new TextureImage(error);
        }
        return result;
    }

    static int shiftHue(int abgr, int index, float[] hsb) {
        if (FastColor.ABGR32.alpha(abgr) == 0) return abgr;
        Color.RGBtoHSB(FastColor.ABGR32.red(abgr), FastColor.ABGR32.green(abgr), FastColor.ABGR32.blue(abgr), hsb);
        int rgb = Color.HSBtoRGB(hsb[0] + (float) index / MerfolkTailColor.COUNT, hsb[1], hsb[2]);
        return FastColor.ABGR32.color(FastColor.ABGR32.alpha(abgr), FastColor.ABGR32.fromArgb32(rgb));
    }
}
