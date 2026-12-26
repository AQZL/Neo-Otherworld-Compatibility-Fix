package com.tensura_tno.client.race;

import software.bernie.geckolib.renderer.GeoRenderer;

final class PlayerLizardmanItemLayer extends BipedRaceItemLayer<PlayerLizardmanAnimatable> {
    PlayerLizardmanItemLayer(GeoRenderer<PlayerLizardmanAnimatable> renderer) {
        super(renderer, "leftItem", "rightItem");
    }
}
