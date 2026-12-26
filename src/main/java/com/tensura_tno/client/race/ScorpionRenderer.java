package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.animation.AnimationState;

public final class ScorpionRenderer extends InsectRenderer<ScorpionPlayer> {
    private static final ScorpionRenderer INSTANCE = new ScorpionRenderer();

    private ScorpionRenderer() {
        super(new Model<>("scorpion_entity", InsectPreview.SCORPION, InsectForm.SCORPION, "prosoma") {
            @Override public void handleAnimations(ScorpionPlayer scorpion, long id, AnimationState<ScorpionPlayer> state, float partial) {
                RacePlayerAnimatable.syncClock(state);
                super.handleAnimations(scorpion, id, state, partial);
            }
        });
    }

    public static boolean appliesTo(Player player) { return INSTANCE.matches(player); }

    static void renderScorpion(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (appliesTo(player)) INSTANCE.draw(event, ScorpionPlayer.get(player));
    }

    @Override boolean rotateOnDeath() { return true; }

    public static boolean renderHand(Player player, ModelPart arm, boolean left, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
        return appliesTo(player) && InsectArm.render(INSTANCE, InsectLimbAnimation.Rig.SCORPION_BODY,
                arm, left, pose, buffers, light);
    }
}
