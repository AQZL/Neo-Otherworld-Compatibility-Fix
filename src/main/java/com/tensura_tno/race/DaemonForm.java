package com.tensura_tno.race;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.HumanFormSkill;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.race.TensuraRace;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public enum DaemonForm {
    NONE, LESSER, ARCH;

    public static DaemonForm forRace(ResourceLocation id) {
        if (id == null || !"tensura".equals(id.getNamespace())) return NONE;
        return switch (id.getPath()) {
            case "lesser_daemon" -> LESSER;
            case "greater_daemon", "arch_daemon", "daemon_lord", "devil_lord" -> ARCH;
            default -> NONE;
        };
    }

    private static final ResourceLocation CORRECTION =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "daemon_model_scale");

    private static DaemonForm raceOf(Player player) {
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        return race == null ? NONE : forRace(race.getRaceId());
    }

    public static boolean updateSize(Player player) {
        var race = raceOf(player);
        var scale = player.getAttribute(Attributes.SCALE);
        if (scale == null) return false;
        if (!player.level().isClientSide()) {
            var bonus = scale.getModifier(TensuraRace.DEFAULT_RACE_ID);
            var correction = scale.getModifier(CORRECTION);
            double amount = race != NONE && bonus != null && bonus.operation() == AttributeModifier.Operation.ADD_VALUE
                    ? -bonus.amount() : 0;
            if ((correction == null ? 0 : correction.amount()) != amount) {
                if (correction != null) scale.removeModifier(CORRECTION);
                if (amount != 0) scale.addTransientModifier(new AttributeModifier(CORRECTION, amount,
                        AttributeModifier.Operation.ADD_VALUE));
            }
        }
        return race == LESSER && !player.isSpectator() && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) == null;
    }

    public static DaemonForm of(Player player) {
        if (player.isSpectator()) return NONE;
        var form = raceOf(player);
        if (form == NONE) return NONE;
        var scale = player.getAttribute(Attributes.SCALE);
        return scale != null && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null ? NONE : form;
    }

    public EntityDimensions dimensions(Pose pose, EntityDimensions original) {
        if (this != LESSER) return original;
        return switch (pose) {
            case STANDING -> resize(original, 1.98f, 1.82f);
            case CROUCHING -> resize(original, 1.50f, 1.32f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 0.65f, 0.42f);
            default -> original;
        };
    }

    private static EntityDimensions resize(EntityDimensions original, float height, float eye) {
        return original.scale(0.76f / original.width(), height / original.height()).withEyeHeight(eye);
    }
}
