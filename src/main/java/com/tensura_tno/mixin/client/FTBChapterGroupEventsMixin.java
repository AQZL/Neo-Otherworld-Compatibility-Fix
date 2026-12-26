package com.tensura_tno.mixin.client;

import com.tensura_tno.ftb.ChapterGroupActivation;
import dev.ftb.mods.ftbquests.events.QuestProgressEventData;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"dev.ftb.mods.ftbquests.quest.Quest", "dev.ftb.mods.ftbquests.quest.task.Task"}, remap = false)
public abstract class FTBChapterGroupEventsMixin {
    @Inject(method = {"onStarted(Ldev/ftb/mods/ftbquests/events/QuestProgressEventData;)V",
            "onCompleted(Ldev/ftb/mods/ftbquests/events/QuestProgressEventData;)V"},
            at = @At("HEAD"), cancellable = true, require = 2)
    private void tensuraTno$stopDisabledProgressEvents(QuestProgressEventData<?> data, CallbackInfo ci) {
        if (ChapterGroupActivation.isDisabled((QuestObjectBase) (Object) this)) ci.cancel();
    }
}
