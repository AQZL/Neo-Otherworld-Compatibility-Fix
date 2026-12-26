package com.tensura_tno.mixin.client;

import com.tensura_tno.ftb.ChapterGroupActivation;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.util.ProgressChange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"dev.ftb.mods.ftbquests.quest.QuestObject", "dev.ftb.mods.ftbquests.quest.task.Task",
        "dev.ftb.mods.ftbquests.quest.reward.Reward"}, remap = false)
public abstract class FTBChapterGroupForceProgressMixin {
    @Inject(method = "forceProgress(Ldev/ftb/mods/ftbquests/quest/TeamData;Ldev/ftb/mods/ftbquests/util/ProgressChange;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$keepDisabledTreeProgress(TeamData data, ProgressChange change, CallbackInfo ci) {
        if (ChapterGroupActivation.isDisabled((QuestObjectBase) (Object) this)) ci.cancel();
    }
}
