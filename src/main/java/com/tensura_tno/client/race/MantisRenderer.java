package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

public final class MantisRenderer extends InsectRenderer<MantisPlayer> {
    private static final MantisRenderer INSTANCE = new MantisRenderer();
    private static final Foreleg SICKLE = new Foreleg("sickle", "femur", -45, -38);

    private MantisRenderer() {
        super(new WingedModel<>("mantis_entity", InsectPreview.MANTIS, InsectForm.MANTIS, MantisPlayer::hasFlightLift));
    }

    public static boolean appliesTo(Player player) { return INSTANCE.matches(player); }

    static void renderMantis(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (appliesTo(player)) INSTANCE.draw(event, MantisPlayer.get(player));
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        return INSTANCE.drawForeleg(player, arm, left, pose, buffers, light, 1.65f, SICKLE);
    }
}
