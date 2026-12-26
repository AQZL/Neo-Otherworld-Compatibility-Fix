package com.tensura_tno.client.race;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public enum InsectPreview {
    ANT("ant", 2.6f), BEE("wasp", 3.0f), BEETLE("beetle", 3.0f), MANTIS("mantis", 2.6f),
    CENTIPEDE("centipede", 5.6f), SCORPION("scorpion", 2.8f);

    private static final InsectPreview[] SLIDES = values();
    private static final ResourceLocation INSECT = ResourceLocation.parse("mysticism:insect");
    final ResourceLocation species;
    public final ResourceLocation portrait;
    private final float turningWidth;

    InsectPreview(String species, float turningWidth) {
        this.species = ResourceLocation.fromNamespaceAndPath("mysticism", species);
        this.turningWidth = turningWidth;
        portrait = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/gui/reincarnation/" + species + "_gui.png");
    }

    float fit(int width, int scale) {
        if (width <= 0 || scale <= 0) return 1;
        return Math.min(2f, width / (turningWidth * scale));
    }

    public static InsectPreview selected(ResourceLocation id) {
        if (INSECT.equals(id)) return slide(Minecraft.getInstance().gui.getGuiTicks());
        return switch (InsectForm.forRace(id)) {
            case ANT -> ANT;
            case BEE -> BEE;
            case BEETLE -> BEETLE;
            case MANTIS -> MANTIS;
            case CENTIPEDE -> CENTIPEDE;
            case SCORPION -> SCORPION;
            default -> null;
        };
    }

    static InsectPreview slide(int ticks) {
        return SLIDES[Math.floorMod(ticks / 40, SLIDES.length)];
    }
}
