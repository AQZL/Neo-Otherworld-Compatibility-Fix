package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tensura_tno.compat.iaf.DragonRemainsSkills;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SkillStorage.class, remap = false)
public abstract class DragonRemainsSkillStorageMixin {
    @Shadow(remap = false)
    public abstract LivingEntity getOwner();

    @Inject(method = "learnSkill(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/network/chat/MutableComponent;)Z",
            at = @At("HEAD"), cancellable = true)
    private void tensuraTno$blockRemainsLearning(ManasSkillInstance instance, MutableComponent message,
            CallbackInfoReturnable<Boolean> cir) {
        if (DragonRemainsSkills.shouldBlock(getOwner())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateSkill", at = @At("HEAD"), cancellable = true)
    private void tensuraTno$blockRemainsUpdate(ManasSkillInstance instance, boolean sync, CallbackInfo ci) {
        if (DragonRemainsSkills.shouldBlock(getOwner())) {
            ci.cancel();
        }
    }

    @Inject(method = "startHoldSkill(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void tensuraTno$blockRemainsCast(ManasSkillInstance instance, int keyNumber, int mode,
            CallbackInfoReturnable<Boolean> cir) {
        if (DragonRemainsSkills.shouldBlock(getOwner())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handleSkillRelease", at = @At("HEAD"), cancellable = true)
    private void tensuraTno$blockRemainsRelease(ManasSkillInstance instance, int keyNumber, int mode,
            boolean heldInterrupt, CallbackInfo ci) {
        if (DragonRemainsSkills.shouldBlock(getOwner())) {
            ci.cancel();
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void tensuraTno$clearLoadedRemainsSkills(CompoundTag data, CallbackInfo ci) {
        DragonRemainsSkills.clearIfRemains((SkillStorage) (Object) this);
    }

    @Inject(method = "handleSkillTick", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$stopRemainsPassiveTick(LivingEntity entity, Level level,
            Skills skills, CallbackInfo ci) {
        if (skills instanceof SkillStorage storage && DragonRemainsSkills.clearIfRemains(storage)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleSkillHeldTick", at = @At("HEAD"), cancellable = true)
    private static void tensuraTno$stopRemainsHeldTick(LivingEntity entity, SkillStorage storage,
            CallbackInfo ci) {
        if (DragonRemainsSkills.clearIfRemains(storage)) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "forgetSkill",
            at = @At(value = "INVOKE", target = "Lio/github/manasmods/manascore/skill/api/SkillEvents$RemoveSkillEvent;removeSkill(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/network/api/util/Changeable;)Ldev/architectury/event/EventResult;"))
    private EventResult tensuraTno$allowRemainsSkillRemoval(EventResult result,
            ResourceLocation skillId, MutableComponent message) {
        return DragonRemainsSkills.shouldBlock(getOwner()) ? EventResult.pass() : result;
    }
}
