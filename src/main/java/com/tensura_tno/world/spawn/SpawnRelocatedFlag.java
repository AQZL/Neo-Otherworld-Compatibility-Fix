package com.tensura_tno.world.spawn;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

public final class SpawnRelocatedFlag extends SavedData {
    static final String DATA_NAME = "tensura_tno_spawn_relocated";

    private static final String NBT_KEY_DONE = "done";

    private boolean done;

    private SpawnRelocatedFlag() {
        this.done = false;
    }

    private static SpawnRelocatedFlag create() {
        return new SpawnRelocatedFlag();
    }

    public static SpawnRelocatedFlag load(CompoundTag tag, HolderLookup.Provider provider) {
        SpawnRelocatedFlag flag = new SpawnRelocatedFlag();
        flag.done = tag.getBoolean(NBT_KEY_DONE);
        return flag;
    }

    public static SpawnRelocatedFlag get(ServerLevel level) {
        DimensionDataStorage storage = level.getDataStorage();
        return storage.computeIfAbsent(
                new SavedData.Factory<>(SpawnRelocatedFlag::create, SpawnRelocatedFlag::load, null),
                DATA_NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean(NBT_KEY_DONE, this.done);
        return tag;
    }

    public boolean isDone() {
        return this.done;
    }

    public void markDone() {
        this.done = true;
        setDirty();
    }
}
