package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.compat.tensurabarriers.BarriersLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "com.tensurabarriers.anchor.BarrierAnchorBlockEntity",
        "com.tensurabarriers.command.BarrierCommand",
        "com.tensurabarriers.command.BarrierDesignCommand",
        "com.tensurabarriers.compat.FtbEssentialsHooks",
        "com.tensurabarriers.events.AccelerationHandler",
        "com.tensurabarriers.events.BarrierEventHandler",
        "com.tensurabarriers.events.BarrierFloatService",
        "com.tensurabarriers.events.BarrierPulseHandler",
        "com.tensurabarriers.events.BlackCasingService",
        "com.tensurabarriers.events.ContainmentService",
        "com.tensurabarriers.events.CustomBarrierService",
        "com.tensurabarriers.events.FullCounterHandler",
        "com.tensurabarriers.events.IndestructibleWallHandler",
        "com.tensurabarriers.events.LastChanceHandler",
        "com.tensurabarriers.events.ModifierCombatHandler",
        "com.tensurabarriers.events.PresetBankService",
        "com.tensurabarriers.events.RepairService",
        "com.tensurabarriers.events.RhoAiasService",
        "com.tensurabarriers.events.SoulConsumeHandler",
        "com.tensurabarriers.events.WornShellService",
        "com.tensurabarriers.magic.SpatialBindMagic",
        "com.tensurabarriers.skill.BarrierArtsSkill",
        "com.tensurabarriers.skill.BarrierMasterSkill",
        "com.tensurabarriers.util.BarrierPerf"
}, remap = false)
public abstract class BarriersCommonLocalizationMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            remap = true), remap = false, require = 0)
    private static MutableComponent tensuraTno$localizeBarrierFeedback(
            String text, Operation<MutableComponent> original) {
        MutableComponent replacement = BarriersLocalization.createComponent(text);
        return replacement == null ? original.call(text) : replacement;
    }
}
