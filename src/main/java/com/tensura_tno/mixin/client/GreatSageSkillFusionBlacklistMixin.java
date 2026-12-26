package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.greatsage.GreatSageSkillBlacklist;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.SkillFusion", remap = false)
public abstract class GreatSageSkillFusionBlacklistMixin {
    @Inject(method = "lambda$register$1(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/network/api/util/Changeable;)Ldev/architectury/event/EventResult;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$ignoreDisabledRemoval(ManasSkillInstance instance, LivingEntity owner,
                                                        Changeable<MutableComponent> message,
                                                        CallbackInfoReturnable<EventResult> cir) {
        if (GreatSageSkillBlacklist.disabled(instance.getSkillId())) cir.setReturnValue(EventResult.pass());
    }

    @Inject(method = "claim(Lnet/minecraft/server/level/ServerPlayer;Lio/github/manasmods/manascore/skill/api/ManasSkill;Lnet/minecraft/resources/ResourceLocation;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$skipDisabledResult(ServerPlayer player, ManasSkill skill, ResourceLocation id,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (GreatSageSkillBlacklist.disabled(id)) cir.setReturnValue(false);
    }

    @Inject(method = "preview(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/List;Ljava/util/List;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;Lnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tensuraTno$skipDisabledPreview(ServerPlayer player, List<ResourceLocation> sources,
                                                     List<Component> names, ResourceLocation result,
                                                     String tier, Component name, CallbackInfo ci) {
        if (GreatSageSkillBlacklist.disabled(result)) ci.cancel();
    }

    @ModifyArgs(method = {
            "claim(Lnet/minecraft/server/level/ServerPlayer;Lio/github/manasmods/manascore/skill/api/ManasSkill;Lnet/minecraft/resources/ResourceLocation;)Z",
            "preview(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/List;Ljava/util/List;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;Lnet/minecraft/network/chat/Component;)V"},
            at = @At(value = "INVOKE", target = "Ldev/dedek/greatsage/network/FusionPayload;<init>(Ljava/util/List;Ljava/util/List;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;Lnet/minecraft/network/chat/Component;)V"),
            remap = false, require = 0)
    private static void tensuraTno$filterDisabledIngredients(Args args) {
        var filtered = GreatSageSkillBlacklist.filterSources(args.get(0), args.get(1));
        args.set(0, filtered.ids());
        args.set(1, filtered.names());
    }
}
