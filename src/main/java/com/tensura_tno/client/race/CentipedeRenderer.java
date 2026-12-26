package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

public final class CentipedeRenderer extends InsectRenderer<CentipedePlayer> {
    private static final CentipedeRenderer INSTANCE = new CentipedeRenderer();

    private static final Foreleg FRONT = new Foreleg("Leg_01", "Leg2_01", -12, 0, -78, 1.08f);

    private CentipedeRenderer() {
        super(new Model<>("centipede_entity", InsectPreview.CENTIPEDE, InsectForm.CENTIPEDE, "Head"));
    }

    @Override String forelegPrefix(boolean left) { return left ? "Left" : "Right"; }

    public static boolean appliesTo(Player player) { return INSTANCE.matches(player); }

    static void renderCentipede(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (appliesTo(player)) INSTANCE.draw(event, CentipedePlayer.get(player));
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        return INSTANCE.drawForeleg(player, arm, left, pose, buffers, light, 1.22f, FRONT);
    }
}
