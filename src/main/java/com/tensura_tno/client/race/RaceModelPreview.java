package com.tensura_tno.client.race;

import com.tensura_tno.compat.EntityRenderPreview;
import com.tensura_tno.race.SculkForm;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.Races;
import io.github.manasmods.manascore.race.impl.TickingRace;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

public final class RaceModelPreview {
    private static final EntityRenderPreview<Races> PREVIEW = new EntityRenderPreview<>();

    private RaceModelPreview() { }

    public static Races current(LivingEntity entity) {
        if (!entity.level().isClientSide()) return null;
        Minecraft client = Minecraft.getInstance();
        boolean clientThread = client.isSameThread();
        return PREVIEW.current(entity, true, clientThread, clientThread && entity == client.player);
    }

    public static void render(LivingEntity entity, ManasRace race, int width, int scale, Runnable renderer) {
        if (race == null || !entity.level().isClientSide()) {
            renderer.run();
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || entity != client.player) {
            renderer.run();
            return;
        }
        InsectPreview insect = InsectPreview.selected(race.getRegistryName());
        if (insect != null) {
            ManasRace species = RaceAPI.getRaceRegistry().get(insect.species);
            if (species != null) race = species;
        }
        float factor = insect == null ? 1 : insect.fit(width, scale);
        var sculk = SculkForm.forRace(race.getRegistryName());
        if (sculk != null && width > 0 && scale > 0) {
            float span = sculk == SculkForm.SCULK_WORM ? 2.05f : 4.1f;
            factor = Math.min(sculk == SculkForm.SCULK_WORM ? 2f : .85f, width / (span * scale));
        }
        PREVIEW.render(entity, new ReadOnlyRaces(Optional.of(race.createDefaultInstance()), insect, factor), renderer);
    }

    static InsectPreview insect(LivingEntity entity) {
        return current(entity) instanceof ReadOnlyRaces preview ? preview.insect : null;
    }

    static float modelScale(LivingEntity entity) {
        return current(entity) instanceof ReadOnlyRaces preview ? preview.modelScale : 1;
    }

    static final class ReadOnlyRaces implements Races {
        private final Optional<ManasRaceInstance> race;
        private final InsectPreview insect;
        private final float modelScale;

        ReadOnlyRaces(Optional<ManasRaceInstance> race) {
            this(race, null, 1);
        }

        ReadOnlyRaces(Optional<ManasRaceInstance> race, InsectPreview insect, float modelScale) {
            this.race = race;
            this.insect = insect;
            this.modelScale = modelScale;
        }

        @Override public Optional<ManasRaceInstance> getRace() { return race; }
        @Override public boolean startHeldAbility() { return false; }
        @Override public void interruptHeldAbility() { }
        @Override public boolean releaseHeldAbility() { return false; }
        @Override public TickingRace getHeldAbility() { return null; }
        @Override public void markDirty() { }

        @Override
        public boolean setRace(ManasRaceInstance instance, boolean evolution,
                               boolean teleportToSpawn, MutableComponent component) {
            return false;
        }
    }
}
