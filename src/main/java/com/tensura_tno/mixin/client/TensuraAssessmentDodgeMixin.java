package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.tensura_tno.client.compat.GreatSageAssessDodgeGuard;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.fml.ModList;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "io.github.manasmods.tensura.handler.client.PlayerInputHandler", remap = false)
public abstract class TensuraAssessmentDodgeMixin {
    @Unique private static final GreatSageAssessDodgeGuard tensuraTno$dodgeGuard = new GreatSageAssessDodgeGuard();
    @Unique private static LocalPlayer tensuraTno$dodgePlayer;

    @WrapOperation(
            method = "lambda$init$3(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/player/Input;)V",
            at = @At(value = "INVOKE",
                    target = "Lio/github/manasmods/manascore/keybind/api/ManasKeybinding;isDown()Z"),
            require = 1)
    private static boolean tensuraTno$assessmentOwnsDodgeInput(
            @Coerce KeyMapping key, Operation<Boolean> original) {
        boolean down = original.call(key);
        if (!ModList.get().isLoaded("greatsage")) return down;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != tensuraTno$dodgePlayer || mc.level == null) {
            tensuraTno$dodgeGuard.reset();
            tensuraTno$dodgePlayer = mc.player;
        }
        if (mc.player == null || mc.level == null) return down;

        boolean usable = mc.screen == null && mc.isWindowActive();

        boolean blocked = tensuraTno$dodgeGuard.blocksDodge(
                GreatSageAssessModeAccessor.tensuraTno$isActive(), usable,
                usable && tensuraTno$physicalDodgeKeyDown(mc, key));
        return down && !blocked;
    }

    @Unique
    private static boolean tensuraTno$physicalDodgeKeyDown(Minecraft mc, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), key.getValue()) == GLFW.GLFW_PRESS;
        }
        if (key.getType() == InputConstants.Type.KEYSYM && key.getValue() != GLFW.GLFW_KEY_UNKNOWN) {
            return InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
        }
        return mapping.isDown();
    }
}
