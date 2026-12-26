package com.tensura_tno.client.race;

import com.tensura_tno.TensuraTNOMod;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

enum OgreHorns {
    TWIN_OBSIDIAN("twin", "obsidian"),
    TWIN_IVORY("twin", "ivory"),
    SINGLE_OBSIDIAN("single", "obsidian"),
    SINGLE_IVORY("single", "ivory");

    private static final OgreHorns[] VARIANTS = values();
    final ResourceLocation model;
    final ResourceLocation texture;

    OgreHorns(String shape, String color) {
        model = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "geo/entity/player_ogre_" + shape + ".geo.json");
        texture = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/entity/player_ogre_" + color + ".png");
    }

    static OgreHorns forPlayer(UUID id) {
        return VARIANTS[Math.floorMod(id.hashCode(), VARIANTS.length)];
    }
}
