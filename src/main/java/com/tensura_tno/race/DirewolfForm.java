package com.tensura_tno.race;

import com.tensura_tno.ability.skill.HumanFormSkill;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class DirewolfForm {
    private DirewolfForm() { }

    public static boolean active(Player player) {
        if (player.isSpectator()) return false;
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null || RaceModelFamily.of(race.getRaceId()) != RaceModelFamily.DIREWOLF) return false;
        var scale = player.getAttribute(Attributes.SCALE);
        return scale == null || scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) == null;
    }

    public static EntityDimensions dimensions(Pose pose, EntityDimensions original) {
        return switch (pose) {
            case STANDING -> resize(original, 1.25f, 1.0f);
            case CROUCHING -> resize(original, 1.08f, 0.84f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 0.60f, 0.42f);
            default -> original;
        };
    }

    private static EntityDimensions resize(EntityDimensions original, float height, float eye) {
        return original.scale(0.78f / original.width(), height / original.height()).withEyeHeight(eye);
    }
}
