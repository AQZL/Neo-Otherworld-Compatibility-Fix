package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.ability.HeldSkillKeyInput;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "io.github.manasmods.tensura.client.TensuraKeybinds", remap = false)
public abstract class TensuraHeldSkillReleaseMixin {
    @WrapOperation(
            method = "onAbilityPressed(I)V",
            at = @At(value = "INVOKE", target = "Lio/github/manasmods/manascore/skill/api/SkillAPI;"
                    + "skillActivationPacket(Lnet/minecraft/resources/ResourceLocation;II)V"),
            require = 1)
    private static void tensuraTno$rememberActivatedSkill(ResourceLocation skillId, int slot, int mode,
                                                        Operation<Void> original) {
        HeldSkillKeyInput.press(skillId, slot, mode);
        original.call(skillId, slot, mode);
    }

    @Inject(method = "onAbilityReleased(I)V", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tensuraTno$releaseActivatedSkill(int slot, CallbackInfo ci) {
        HeldSkillKeyInput.release(slot);
        ci.cancel();
    }
}
