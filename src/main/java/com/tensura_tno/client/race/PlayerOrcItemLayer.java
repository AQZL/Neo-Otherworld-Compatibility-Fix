package com.tensura_tno.client.race;

import software.bernie.geckolib.renderer.GeoRenderer;

final class PlayerOrcItemLayer extends BipedRaceItemLayer<PlayerOrcAnimatable> {
    PlayerOrcItemLayer(GeoRenderer<PlayerOrcAnimatable> renderer) {
        super(renderer, "LeftHand", "RightHand");
    }
}
