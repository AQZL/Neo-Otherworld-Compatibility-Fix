package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

public final class AntRenderer extends InsectRenderer<AntPlayer> {
    private static final AntRenderer INSTANCE = new AntRenderer();

    private AntRenderer() { super(new Model<>("ant_entity", InsectPreview.ANT, InsectForm.ANT)); }

    public static boolean appliesTo(Player player) { return INSTANCE.matches(player); }

    static void renderAnt(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (appliesTo(player)) INSTANCE.draw(event, AntPlayer.get(player));
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        return INSTANCE.drawForeleg(player, arm, left, pose, buffers, light, 1.55f);
    }
}
