package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageVoiceArguments;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.VoiceService", remap = false)
public abstract class GreatSageVoiceServiceChineseMixin {
    @Shadow(remap = false)
    private static List<ManasSkillInstance> ownedSkills(ServerPlayer player) {
        throw new AssertionError("Mixin shadow");
    }

    @Inject(method = "find(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$findChineseSkill(ServerPlayer player, String argument,
                                                   CallbackInfoReturnable<ManasSkillInstance> cir) {
        if (GreatSageVoiceArguments.isMarked(argument)) {
            cir.setReturnValue(GreatSageVoiceArguments.findExact(ownedSkills(player),
                    GreatSageVoiceArguments.skillId(argument), ManasSkillInstance::getSkillId));
        }
    }

    @Inject(method = "lookup(Ljava/lang/String;)Lio/github/manasmods/tensura/ability/skill/Skill;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$lookupChineseSkill(String argument, CallbackInfoReturnable<Skill> cir) {
        if (GreatSageVoiceArguments.isMarked(argument)) {
            cir.setReturnValue(GreatSageVoiceArguments.lookupSkill(argument));
        }
    }

    @Inject(method = "matches(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$matchChineseItem(ItemStack stack, String argument,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (GreatSageVoiceArguments.isMarked(argument)) {
            cir.setReturnValue(GreatSageVoiceArguments.matchesItem(stack, argument));
        }
    }
}
