package com.tensura_tno.race;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.HumanFormSkill;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.impl.RaceStorage;
import io.github.manasmods.manascore.storage.api.StorageHolder;
import io.github.manasmods.tensura.race.TensuraRace;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public enum InsectForm {
    NONE, ANT, ANT_INSECTAR, BEE, BEE_INSECTAR, BEETLE, BEETLE_INSECTAR, MANTIS, MANTIS_INSECTAR,
    CENTIPEDE, CENTIPEDE_INSECTAR, SCORPION, SCORPION_INSECTAR;

    private static final ResourceLocation CORRECTION =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "insectar_scale");

    public static InsectForm forRace(ResourceLocation id) {
        if (id == null || !"mysticism".equals(id.getNamespace())) return NONE;
        return switch (id.getPath()) {
            case "ant", "fire_ant", "hardshell_ant" -> ANT;
            case "fire_ant_insectar", "fire_ant_savant", "flame_soul_insect", "divine_fire_ant",
                 "hardshell_ant_insectar", "hardshell_ant_savant", "earth_soul_insect", "divine_hardshell_ant" -> ANT_INSECTAR;
            case "wasp", "army_wasp", "queen_wasp" -> BEE;
            case "army_wasp_insectar", "army_wasp_savant", "wind_soul_insect", "divine_army_wasp",
                 "queen_wasp_insectar", "queen_wasp_savant", "star_soul_insect", "divine_queen_wasp" -> BEE_INSECTAR;
            case "beetle", "stag_beetle", "drone_beetle" -> BEETLE;
            case "stag_beetle_insectar", "stag_beetle_savant", "fantasy_soul_insect", "divine_stag_beetle",
                 "drone_beetle_insectar", "drone_beetle_savant", "lightning_soul_insect", "divine_drone_beetle" -> BEETLE_INSECTAR;
            case "mantis", "preying_mantis", "lixivant_mantis" -> MANTIS;
            case "preying_mantis_insectar", "preying_mantis_savant", "steel_soul_insect", "divine_preying_mantis",
                 "lixivant_mantis_insectar", "lixivant_mantis_savant", "corrosion_soul_insect", "divine_lixivant_mantis" -> MANTIS_INSECTAR;
            case "centipede", "blue_centipede", "purple_centipede", "yellow_centipede" -> CENTIPEDE;
            case "blue_centipede_insectar", "blue_centipede_savant", "water_soul_insect", "divine_blue_centipede",
                 "purple_centipede_insectar", "purple_centipede_savant", "spatial_soul_insect", "divine_purple_centipede",
                 "yellow_centipede_insectar", "yellow_centipede_savant", "paralysis_soul_insect", "divine_yellow_centipede" -> CENTIPEDE_INSECTAR;
            case "scorpion", "loxodrome_scorpion", "singularity_scorpion" -> SCORPION;
            case "loxodrome_scorpion_insectar", "loxodrome_scorpion_savant", "poison_soul_insect", "divine_loxodrome_scorpion",
                 "singularity_scorpion_insectar", "singularity_scorpion_savant", "gravity_soul_insect", "divine_singularity_scorpion" -> SCORPION_INSECTAR;
            default -> NONE;
        };
    }

    public static InsectForm of(Player player) {
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        return race == null ? NONE : forRace(race.getRaceId()).visibleForm(player);
    }

    private InsectForm visibleForm(Player player) {
        if (this == NONE || player.isSpectator()) return NONE;
        var scale = player.getAttribute(Attributes.SCALE);
        return scale != null && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null ? NONE : this;
    }

    public static InsectForm updateSize(Player player) {
        var race = ((StorageHolder) player).manasCore$getStorage(RaceStorage.getKey()).getRace().orElse(null);
        InsectForm form = race == null ? NONE : forRace(race.getRaceId());
        if (!player.level().isClientSide()) {
            var scale = player.getAttribute(Attributes.SCALE);
            if (scale != null) {
                var correction = scale.getModifier(CORRECTION);
                double amount = form.scaleCorrection(scale.getModifier(TensuraRace.DEFAULT_RACE_ID));
                if ((correction == null ? 0 : correction.amount()) != amount) {
                    if (correction != null) scale.removeModifier(CORRECTION);
                    if (amount != 0) scale.addTransientModifier(new AttributeModifier(CORRECTION, amount,
                            AttributeModifier.Operation.ADD_VALUE));
                }
            }
        }
        return form.visibleForm(player);
    }

    double scaleCorrection(AttributeModifier bonus) {
        if (bonus == null || bonus.operation() != AttributeModifier.Operation.ADD_VALUE) return 0;
        return switch (this) {
            case ANT_INSECTAR, BEE_INSECTAR, BEETLE_INSECTAR, MANTIS_INSECTAR, CENTIPEDE_INSECTAR, SCORPION_INSECTAR -> -bonus.amount();
            default -> 0;
        };
    }

    public EntityDimensions dimensions(Pose pose, EntityDimensions original) {
        if (this == SCORPION) return switch (pose) {
            case STANDING -> resize(original, 1.40f, 0.58f, 0.42f);
            case CROUCHING -> resize(original, 1.40f, 0.48f, 0.32f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 1.40f, 0.45f, 0.30f);
            default -> original;
        };

        if (this == CENTIPEDE) return switch (pose) {
            case STANDING -> resize(original, 1.48f, 0.60f, 0.44f);
            case CROUCHING -> resize(original, 1.48f, 0.50f, 0.34f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 1.48f, 0.46f, 0.32f);
            default -> original;
        };
        if (this == MANTIS) return switch (pose) {
            case STANDING -> resize(original, 1.32f, 1.25f, 1.12f);
            case CROUCHING -> resize(original, 1.32f, 1.03f, 0.89f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 1.32f, 0.90f, 0.77f);
            default -> original;
        };
        if (this == BEETLE) return switch (pose) {
            case STANDING -> resize(original, 1.36f, 0.88f, 0.48f);
            case CROUCHING -> resize(original, 1.36f, 0.79f, 0.36f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, 1.36f, 0.65f, 0.34f);
            default -> original;
        };
        if (this != ANT && this != BEE) return original;
        float width = this == BEE ? 1.20f : 1.18f;
        return switch (pose) {
            case STANDING -> resize(original, width, 0.80f, this == BEE ? 0.55f : 0.51f);
            case CROUCHING -> resize(original, width, 0.69f, this == BEE ? 0.46f : 0.41f);
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> resize(original, width, 0.58f, 0.38f);
            default -> original;
        };
    }

    private static EntityDimensions resize(EntityDimensions original, float width, float height, float eye) {
        return original.scale(width / original.width(), height / original.height()).withEyeHeight(eye);
    }
}
