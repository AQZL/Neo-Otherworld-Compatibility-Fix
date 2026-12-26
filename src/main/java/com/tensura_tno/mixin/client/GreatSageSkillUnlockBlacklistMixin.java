package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.SkillUnlockListener", remap = false)
public abstract class GreatSageSkillUnlockBlacklistMixin {
    @Inject(method = "lambda$register$0(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/network/api/util/Changeable;)Ldev/architectury/event/EventResult;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$skipDisabledAnnouncement(ManasSkillInstance instance, LivingEntity owner,
                                                           Changeable<MutableComponent> message,
                                                           CallbackInfoReturnable<EventResult> cir) {
        if (GreatSageSkillBlacklist.disabled(instance.getSkillId())) cir.setReturnValue(EventResult.pass());
    }
}
