package com.tensura_tno.mixin.client;

import com.tensura_tno.ftb.ChapterGroupActivation;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.quest.task.Task", remap = false)
public abstract class FTBChapterGroupTaskMixin {
    @Inject(method = "submitTask(Ldev/ftb/mods/ftbquests/quest/TeamData;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$stopDisabledSubmission(TeamData data, ServerPlayer player, CallbackInfo ci) {
        if (ChapterGroupActivation.isDisabled((QuestObjectBase) (Object) this)) ci.cancel();
    }

    @Inject(method = "checkTaskSequence(Ldev/ftb/mods/ftbquests/quest/TeamData;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$stopDisabledResourceTasks(TeamData data, CallbackInfoReturnable<Boolean> cir) {
        if (ChapterGroupActivation.isDisabled((QuestObjectBase) (Object) this)) cir.setReturnValue(false);
    }
}
