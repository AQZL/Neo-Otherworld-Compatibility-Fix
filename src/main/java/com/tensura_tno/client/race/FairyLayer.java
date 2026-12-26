package com.tensura_tno.client.race;

import com.tensura_tno.race.RaceModelFamily;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;

public final class FairyLayer extends PlayerAccessoryLayer<FairyPlayer> {
    public FairyLayer(PlayerRenderer parent) {
        super(parent, "player_fairy");
    }

    @Override
    FairyPlayer forPlayer(AbstractClientPlayer player) {
        return matches(player, RaceModelFamily.FAIRY) ? FairyPlayer.get(player) : null;
    }

    @Override
    RenderType renderType(ResourceLocation texture, boolean ghost) {
        return RenderType.entityTranslucentCull(texture);
    }
}
