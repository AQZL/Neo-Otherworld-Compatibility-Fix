package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.tensura_tno.client.compat.GreatSageAssessKeyGesture;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.GreatSageKeys", remap = false)
public abstract class GreatSageAssessKeyMixin {
    @Shadow @Final private static KeyMapping ASSESS;
    @Shadow @Final private static KeyMapping SCAN;
    @Shadow private static boolean scanHeld;
    @Shadow private static boolean hasSage(LocalPlayer player) { throw new AssertionError(); }

    @Unique private static final GreatSageAssessKeyGesture tensuraTno$assessGesture = new GreatSageAssessKeyGesture();

    @Inject(method = "warnIfConflicting(Lnet/minecraft/client/Minecraft;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tensuraTno$hideKeyConflictWarning(Minecraft minecraft, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "onClientTick(Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;)V",
            at = @At("HEAD"), require = 0)
    private static void tensuraTno$updateAssessmentGesture(ClientTickEvent.Post event, CallbackInfo ci) {
        boolean clicked = false;
        while (ASSESS.consumeClick()) clicked = true;
        Minecraft mc = Minecraft.getInstance();
        boolean usable = mc.player != null && mc.level != null && mc.screen == null
                && mc.isWindowActive() && hasSage(mc.player);
        boolean down = usable && tensuraTno$physicalAssessmentKeyDown(mc);
        boolean bindingAllowed = usable && ASSESS.isConflictContextAndModifierActive();
        boolean startRequested = clicked || ASSESS.isDown();
        boolean active = GreatSageAssessModeAccessor.tensuraTno$isActive();
        GreatSageAssessKeyGesture.Action action = tensuraTno$assessGesture.update(
                Util.getMillis(), down, startRequested, usable, bindingAllowed, active);
        if (action == GreatSageAssessKeyGesture.Action.OPEN || action == GreatSageAssessKeyGesture.Action.CLOSE) {
            GreatSageAssessModeAccessor.tensuraTno$toggle();
        }
        if (!usable && scanHeld) {
            GreatSageAssessModeAccessor.tensuraTno$release();
            scanHeld = false;
        }
    }

    @Unique
    private static boolean tensuraTno$physicalAssessmentKeyDown(Minecraft mc) {
        InputConstants.Key key = ASSESS.getKey();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), key.getValue()) == GLFW.GLFW_PRESS;
        }
        if (key.getType() == InputConstants.Type.KEYSYM && key.getValue() != GLFW.GLFW_KEY_UNKNOWN) {
            return InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
        }
        return ASSESS.isDown();
    }

    @WrapOperation(method = "onClientTick(Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z"), require = 0)
    private static boolean tensuraTno$disableRepeatedAssessmentToggle(KeyMapping key, Operation<Boolean> original) {
        return key != ASSESS && original.call(key);
    }

    @WrapOperation(method = "onClientTick(Lnet/neoforged/neoforge/client/event/ClientTickEvent$Post;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"), require = 0)
    private static boolean tensuraTno$scanWithAssessmentKey(KeyMapping key, Operation<Boolean> original) {
        return key == SCAN ? tensuraTno$assessGesture.scanning() : original.call(key);
    }

    @WrapOperation(method = "onRegisterKeys(Lnet/neoforged/neoforge/client/event/RegisterKeyMappingsEvent;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/client/event/RegisterKeyMappingsEvent;register(Lnet/minecraft/client/KeyMapping;)V"),
            require = 0)
    private static void tensuraTno$hideObsoleteSeparateScanBinding(
            RegisterKeyMappingsEvent event, KeyMapping key, Operation<Void> original) {
        if (key != SCAN) original.call(event, key);
    }
}
