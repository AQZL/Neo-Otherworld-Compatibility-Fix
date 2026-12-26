package com.tensura_tno.ftb.tasks;

import com.tensura_tno.ftb.STExtrasHelper;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.AbstractBooleanTask;
import dev.ftb.mods.ftbquests.quest.task.TaskType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;

public class STExtrasQuestTask extends AbstractBooleanTask {
    public static TaskType STEXTRAS_QUEST;

    private String category = "DAILY";

    private boolean autoReset = true;

    public STExtrasQuestTask(long id, Quest quest) {
        super(id, quest);
    }

    @Override
    public TaskType getType() {
        return STEXTRAS_QUEST;
    }

    @Override
    public boolean canSubmit(TeamData teamData, ServerPlayer player) {
        if (player == null) return false;
        if (!STExtrasHelper.isLoaded()) return false;
        Set<ResourceLocation> active    = STExtrasHelper.getActiveQuests(player, category);
        Set<ResourceLocation> completed = STExtrasHelper.getCompletedQuests(player, category);

        if (active == null || completed == null) return false;
        return active.isEmpty() && !completed.isEmpty();
    }

    @Override
    public void writeData(CompoundTag nbt, HolderLookup.Provider provider) {
        super.writeData(nbt, provider);
        nbt.putString("category", category);
        nbt.putBoolean("autoReset", autoReset);
    }

    @Override
    public void readData(CompoundTag nbt, HolderLookup.Provider provider) {
        super.readData(nbt, provider);
        String cat = nbt.getString("category");
        category = cat.isEmpty() ? "DAILY" : cat;
        autoReset = nbt.getBoolean("autoReset");
    }

    @Override
    public void writeNetData(RegistryFriendlyByteBuf buffer) {
        super.writeNetData(buffer);
        buffer.writeUtf(category);
        buffer.writeBoolean(autoReset);
    }

    @Override
    public void readNetData(RegistryFriendlyByteBuf buffer) {
        super.readNetData(buffer);
        category = buffer.readUtf();
        autoReset = buffer.readBoolean();
    }

    @Override
    public void fillConfigGroup(ConfigGroup config) {
        super.fillConfigGroup(config);

        config.addString("category", category, v -> category = v, "DAILY")
              .setNameKey("tensura_tno.task.stextras_quest.category");

        config.addBool("autoReset", autoReset, v -> autoReset = v, true)
              .setNameKey("tensura_tno.task.stextras_quest.auto_reset");
    }

    @Override
    public int autoSubmitOnPlayerTick() {
        return 20;
    }

    public String getCategory() {
        return category;
    }

    public boolean isAutoReset() {
        return autoReset;
    }
}
