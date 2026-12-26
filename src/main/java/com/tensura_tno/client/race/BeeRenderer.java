package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

public final class BeeRenderer extends InsectRenderer<BeePlayer> {
    private static final BeeRenderer INSTANCE = new BeeRenderer();

    private BeeRenderer() {
        super(new WingedModel<>("bee_entity", InsectPreview.BEE, InsectForm.BEE, BeePlayer::hasFlightLift));
    }

    public static boolean appliesTo(Player player) { return INSTANCE.matches(player); }

    static void renderBee(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (appliesTo(player)) INSTANCE.draw(event, BeePlayer.get(player));
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        return INSTANCE.drawForeleg(player, arm, left, pose, buffers, light, 2.05f);
    }
}
