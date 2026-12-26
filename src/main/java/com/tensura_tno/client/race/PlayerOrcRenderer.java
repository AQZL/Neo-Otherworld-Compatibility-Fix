package com.tensura_tno.client.race;

public final class PlayerOrcRenderer extends BipedRaceRenderer<PlayerOrcAnimatable> {
    public PlayerOrcRenderer() {
        super(new PlayerOrcGeoModel(), 2.5f, 0.55f);
        addRenderLayer(new PlayerOrcArmorLayer(this));
        addRenderLayer(new BipedRaceElytraLayer<>(this, "Chest", 2f, 4f, 1.3f));
        addRenderLayer(new PlayerOrcItemLayer(this));
    }
}
