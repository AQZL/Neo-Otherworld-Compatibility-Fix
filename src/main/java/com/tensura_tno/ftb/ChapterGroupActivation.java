package com.tensura_tno.ftb;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.ChapterGroup;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public final class ChapterGroupActivation {
    public static final String DISABLED_TAG = "tensura_tno_disabled_chapter_group";

    private ChapterGroupActivation() {}

    public static boolean isEnabled(@Nullable ChapterGroup group) {
        return group == null || !group.hasTag(DISABLED_TAG);
    }

    public static boolean isDisabled(@Nullable QuestObjectBase object) {
        if (object == null) return false;
        if (object instanceof ChapterGroup group) return !isEnabled(group);
        Chapter chapter = object.getQuestChapter();
        return chapter != null && !isEnabled(chapter.getGroup());
    }

    public static void addActivationOption(ChapterGroup group, ConfigGroup config) {
        config.addBool("tensura_tno_enabled", isEnabled(group),
                        enabled -> setEnabled(group, enabled), true)
                .setNameKey("tensura_tno.ftbquests.enable_chapter_group_tasks");
    }

    public static void setEnabled(ChapterGroup group, boolean enabled) {
        ChapterGroupVisibility.TagAccess access = (ChapterGroupVisibility.TagAccess) group;
        List<String> tags = new ArrayList<>(access.tensuraTno$getQuestTags());
        tags.removeIf(DISABLED_TAG::equals);
        if (!enabled) tags.add(DISABLED_TAG);
        access.tensuraTno$setQuestTags(tags);
        group.clearCachedData();
        if (group.getQuestFile() != null) group.getQuestFile().clearCachedProgress();
    }
}
