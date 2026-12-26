package com.tensura_tno.mixin.client;

import com.tensura_tno.ftb.ChapterGroupActivation;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import dev.ftb.mods.ftbquests.quest.reward.RewardClaimType;
import dev.ftb.mods.ftbquests.quest.task.Task;
import java.util.Date;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.quest.TeamData", remap = false)
public abstract class FTBChapterGroupProgressMixin {
    @Shadow public abstract BaseQuestFile getFile();
    @Shadow public abstract boolean isRewardClaimed(UUID player, Reward reward);

    @Inject(method = "canStartTasks(Ldev/ftb/mods/ftbquests/quest/Quest;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$checkGroupBeforeStarting(Quest quest, CallbackInfoReturnable<Boolean> cir) {
        if (ChapterGroupActivation.isDisabled(quest)) cir.setReturnValue(false);
    }

    @Inject(method = "canStartTasks(Ldev/ftb/mods/ftbquests/quest/Quest;Z)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$checkGroupBeforeFlexibleStarting(Quest quest, boolean allowFlexible,
            CallbackInfoReturnable<Boolean> cir) {
        if (ChapterGroupActivation.isDisabled(quest)) cir.setReturnValue(false);
    }

    @Inject(method = "setProgress(Ldev/ftb/mods/ftbquests/quest/task/Task;J)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$freezeDisabledTaskProgress(Task task, long progress, CallbackInfo ci) {
        if (ChapterGroupActivation.isDisabled(task)) ci.cancel();
    }

    @Inject(method = "markTaskCompleted(Ldev/ftb/mods/ftbquests/quest/task/Task;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$pauseDeferredCompletion(Task task, CallbackInfo ci) {
        if (ChapterGroupActivation.isDisabled(task)) ci.cancel();
    }

    @Inject(method = {"setStarted(JLjava/util/Date;)Z", "setCompleted(JLjava/util/Date;)Z"},
            at = @At("HEAD"), cancellable = true, require = 2)
    private void tensuraTno$blockNewDisabledTimestamps(long id, Date date, CallbackInfoReturnable<Boolean> cir) {
        if (date != null && ChapterGroupActivation.isDisabled(getFile().getBase(id))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isRewardBlocked(Ldev/ftb/mods/ftbquests/quest/reward/Reward;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$blockDisabledGroupRewards(Reward reward, CallbackInfoReturnable<Boolean> cir) {
        if (ChapterGroupActivation.isDisabled(reward)) cir.setReturnValue(true);
    }

    @Inject(method = "getClaimType(Ljava/util/UUID;Ldev/ftb/mods/ftbquests/quest/reward/Reward;)Ldev/ftb/mods/ftbquests/quest/reward/RewardClaimType;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$showDisabledRewardsUnavailable(UUID player, Reward reward,
            CallbackInfoReturnable<RewardClaimType> cir) {
        if (ChapterGroupActivation.isDisabled(reward) && !isRewardClaimed(player, reward)) {
            cir.setReturnValue(RewardClaimType.CANT_CLAIM);
        }
    }

    @Inject(method = "hasUnclaimedRewards(Ljava/util/UUID;Ldev/ftb/mods/ftbquests/quest/QuestObject;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$hideDisabledRewardPrompt(UUID player, QuestObject object,
            CallbackInfoReturnable<Boolean> cir) {
        if (ChapterGroupActivation.isDisabled(object)) cir.setReturnValue(false);
    }

    @Inject(method = "getCannotStartReason(Ldev/ftb/mods/ftbquests/quest/Quest;)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$explainDisabledGroup(Quest quest, CallbackInfoReturnable<Component> cir) {
        if (ChapterGroupActivation.isDisabled(quest)) {
            cir.setReturnValue(Component.translatable("tensura_tno.ftbquests.chapter_group_tasks_disabled"));
        }
    }
}
