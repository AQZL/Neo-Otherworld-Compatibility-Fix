package com.tensura_tno.mixin.client;

import com.tensura_tno.network.SculkCast;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ManasSkillInstance.class, remap = false)
public abstract class SculkSkillAnimationMixin {
    @Shadow public abstract ResourceLocation getSkillId();
    @Shadow public abstract boolean onCoolDown(int mode);

    @Inject(method = "onPressed", at = @At("RETURN"))
    private void tno$sculkPress(LivingEntity entity, int key, int mode, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer player)) return;
        var skill = getSkillId();
        boolean cast = switch (skill.toString()) {
            case "tensura:ultrasonic_waves", "tensura:heat_wave", "mysticism:discharge",
                 "mysticism:dissonance", "mysticism:hell_hall" -> mode == 0 && onCoolDown(mode);
            case "tensura:lightning_manipulation", "tensura:lightning_domination" ->
                    player.level().isThundering() && player.swinging && player.swingTime == -1;
            default -> false;
        };
        if (cast) SculkCast.send(player, skill);
    }

    @Inject(method = "onToggleOn", at = @At("RETURN"))
    private void tno$sculkToggle(LivingEntity entity, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer player)) return;
        var skill = getSkillId();
        switch (skill.toString()) {
            case "tensura:sense_soundwave", "tensura:divine_ki_release" -> SculkCast.send(player, skill);
        }
    }

    @Inject(method = "onHeld", at = @At("RETURN"))
    private void tno$sculkChannel(LivingEntity entity, int ticks, int mode, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof ServerPlayer player) || ticks % 45 != 0 || !cir.getReturnValueZ()) return;
        var skill = getSkillId();
        if (skill.toString().equals("tensura:flame_breath") || (mode == 1 && skill.toString().equals("tensura:heat_wave"))) {
            SculkCast.send(player, skill);
        }
    }
}
