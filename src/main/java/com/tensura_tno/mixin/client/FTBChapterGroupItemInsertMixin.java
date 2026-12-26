package com.tensura_tno.mixin.client;

import com.tensura_tno.ftb.ChapterGroupActivation;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.quest.task.ItemTask", remap = false)
public abstract class FTBChapterGroupItemInsertMixin {
    @Inject(method = "insert(Ldev/ftb/mods/ftbquests/quest/TeamData;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void tensuraTno$keepDisabledTaskItems(TeamData data, ItemStack stack, boolean simulate,
            CallbackInfoReturnable<ItemStack> cir) {
        if (ChapterGroupActivation.isDisabled((QuestObjectBase) (Object) this)) cir.setReturnValue(stack);
    }
}
