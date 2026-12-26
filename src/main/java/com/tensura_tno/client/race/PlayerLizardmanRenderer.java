package com.tensura_tno.client.race;

public final class PlayerLizardmanRenderer extends BipedRaceRenderer<PlayerLizardmanAnimatable> {
    public PlayerLizardmanRenderer() {
        super(new PlayerLizardmanGeoModel(), 1.95f, 0.65f);
        addRenderLayer(new PlayerLizardmanArmorLayer(this));
        addRenderLayer(new BipedRaceElytraLayer<>(this, "body2", 1f, 2.5f, 1.05f));
        addRenderLayer(new PlayerLizardmanItemLayer(this));
    }
}
