package com.tensura_tno.race;

import com.tensura_tno.ability.skill.HumanFormSkill;
import io.github.manasmods.manascore.race.impl.RaceStorage;
import io.github.manasmods.manascore.storage.api.StorageHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public enum SculkForm {
    SCULK_WORM(12, 9, 5),
    SOUL_SHRIEKER(14, 12, 6.5f),
    WARDEN(21, 22, 15.5f),
    SOUL_ABERRATION(19, 35, 28),
    REAPER_ABERRATION(20, 35, 28),
    MOLTEN_PERFORATOR(15, 11.5f, 6.5f),
    MAGMA_WORM(18, 21.5f, 14.5f),
    ENFLAMED_ABERRATION(22, 23, 13),
    VIOLENCE_DEITY(26, 28, 16),
    CHARGED_PERFORATOR(14, 10, 5.5f),
    OVERLOADING_WORM(17, 18, 13.5f),
    LIGHTNING_ABERRATION(18, 19.5f, 15),
    DISSONANCE_DEITY(20, 35, 28);

    private static final Map<ResourceLocation, SculkForm> BY_RACE = new HashMap<>();
    static {
        for (var form : values()) BY_RACE.put(ResourceLocation.fromNamespaceAndPath("mysticism", form.path), form);
    }

    public final String path = name().toLowerCase(Locale.ROOT);
    public final float width, height, eye;

    SculkForm(float width, float height, float eye) {
        this.width = width / 16;
        this.height = height / 16;
        this.eye = eye / 16;
    }

    public static @Nullable SculkForm forRace(@Nullable ResourceLocation id) { return BY_RACE.get(id); }

    public static @Nullable SculkForm physical(Player player) {
        var race = ((StorageHolder) player).manasCore$getStorage(RaceStorage.getKey()).getRace().orElse(null);
        var form = race == null ? null : forRace(race.getRaceId());
        return form != null && visible(player) ? form : null;
    }

    private static boolean visible(Player player) {
        if (player.isSpectator()) return false;
        var scale = player.getAttribute(Attributes.SCALE);
        return scale == null || scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) == null;
    }

    public boolean floating() {
        return this == SOUL_ABERRATION || this == REAPER_ABERRATION || this == DISSONANCE_DEITY;
    }

    public boolean quadruped() {
        return this == WARDEN || this == ENFLAMED_ABERRATION || this == VIOLENCE_DEITY || this == LIGHTNING_ABERRATION;
    }

    public float posture(Pose pose) {
        return switch (pose) {
            case CROUCHING -> .85f;
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> floating() ? .62f : quadruped() ? .70f : .80f;
            default -> 1;
        };
    }

    public EntityDimensions dimensions(Pose pose, EntityDimensions original) {
        return switch (pose) {
            case STANDING, CROUCHING, SWIMMING, FALL_FLYING, SPIN_ATTACK -> {
                float y = posture(pose);
                yield original.scale(width / original.width(), height * y / original.height()).withEyeHeight(eye * y);
            }
            default -> original;
        };
    }
}
