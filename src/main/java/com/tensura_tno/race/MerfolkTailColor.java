package com.tensura_tno.race;

import com.tensura_tno.TensuraTNOMod;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class MerfolkTailColor {
    public static final int COUNT = 36;
    private static final String KEY = "tensura_tno:tail_color";
    private static final int MIN_STEP = COUNT / 6;

    private MerfolkTailColor() { }

    public static int read(CompoundTag tag) {
        if (tag == null || !tag.contains(KEY, Tag.TAG_INT)) return -1;
        int index = tag.getInt(KEY);
        return index >= 0 && index < COUNT ? index : -1;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RaceAPI.getRaceFrom(player).getRace().ifPresent(race -> ensureColor(player, race, true));
        }
    }

    public static void ensureColor(ServerPlayer player, ManasRaceInstance race, boolean restore) {
        if (RaceModelFamily.of(race.getRaceId()) != RaceModelFamily.MERFOLK) return;
        CompoundTag data = player.getPersistentData();
        CompoundTag history = data.getCompound(Player.PERSISTED_NBT_TAG);
        int current = read(race.getTag());
        int previous = read(history);
        int color = inheritedColor(current, previous, restore);
        if (color < 0) {
            long occupied = 0;
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (other == player) continue;
                var instance = RaceAPI.getRaceFrom(other).getRace().orElse(null);
                if (instance == null || RaceModelFamily.of(instance.getRaceId()) != RaceModelFamily.MERFOLK) continue;
                int used = read(instance.getTag());
                if (used >= 0) occupied |= 1L << used;
            }
            color = choose(player.getRandom(), previous, occupied);
        }
        if (current != color) {
            race.getOrCreateTag().putInt(KEY, color);
            race.markDirty();
            RaceAPI.getRaceFrom(player).markDirty();
        }
        history.putInt(KEY, color);
        data.put(Player.PERSISTED_NBT_TAG, history);
    }

    static int inheritedColor(int current, int previous, boolean restore) {
        return current >= 0 || !restore ? current : previous;
    }

    static int choose(RandomSource random, int previous, long occupied) {
        long eligible = 0;
        for (int i = 0; i < COUNT; i++) {
            int delta = Math.abs(i - previous);
            if (previous < 0 || previous >= COUNT || Math.min(delta, COUNT - delta) >= MIN_STEP) eligible |= 1L << i;
        }
        long choices = eligible & ~occupied;
        if (choices == 0) choices = eligible;
        int skip = random.nextInt(Long.bitCount(choices));
        for (int i = 0; i < skip; i++) choices &= choices - 1;
        return Long.numberOfTrailingZeros(choices);
    }
}
