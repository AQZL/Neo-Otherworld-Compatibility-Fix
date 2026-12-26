package com.tensura_tno.race.fox_spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public final class SpiritSummonLifecycle {
    private static final String TAG_SUMMONING = "tensura_tno_spirit_summoning";
    private static final String TAG_LAST_PROGRESS = "tensura_tno_spirit_summoning_progress";
    private static final String TAG_WAS_INVULNERABLE = "tensura_tno_spirit_summoning_invulnerable";
    private static final int ABANDONED_TICKS = 100;

    private SpiritSummonLifecycle() {
    }

    public static boolean isSummoning(Entity entity) {
        Entity root = SpiritSummonEntityHelper.getRootEntity(entity);
        return root != null && root.getPersistentData().getBoolean(TAG_SUMMONING);
    }

    public static void begin(Mob summon, ServerPlayer owner) {
        SpiritSummonEntityHelper.markSpiritSummon(summon, owner);
        CompoundTag tag = summon.getPersistentData();
        tag.putBoolean(TAG_WAS_INVULNERABLE, summon.isInvulnerable());
        tag.putBoolean(TAG_SUMMONING, true);
        refresh(summon);
    }

    public static void refresh(Mob summon) {
        summon.getPersistentData().putLong(TAG_LAST_PROGRESS, summon.level().getGameTime());
        summon.setInvulnerable(true);
        summon.setNoAi(true);
        summon.noPhysics = true;
        summon.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    public static boolean isAbandoned(Mob summon) {
        long elapsed = summon.level().getGameTime() - summon.getPersistentData().getLong(TAG_LAST_PROGRESS);
        return elapsed < 0 || elapsed > ABANDONED_TICKS;
    }

    public static void finish(Mob summon) {
        CompoundTag tag = summon.getPersistentData();
        summon.setInvulnerable(tag.getBoolean(TAG_WAS_INVULNERABLE));
        summon.setNoAi(false);
        summon.noPhysics = false;
        tag.remove(TAG_SUMMONING);
        tag.remove(TAG_LAST_PROGRESS);
        tag.remove(TAG_WAS_INVULNERABLE);
    }
}
