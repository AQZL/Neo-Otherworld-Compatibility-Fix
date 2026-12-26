package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.compat.GreatSageReincarnationVoice;
import com.tensura_tno.client.screen.GreatSageRaceSelectionState;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ReincarnationScreen.class, priority = 900)
public abstract class ReincarnationScreenGreatSageMixin {
    @Shadow protected abstract int getSelectedIndex();
    @Shadow protected abstract ManasRace getSelectedRace();
    @Shadow protected abstract boolean mouseOverSubmitButton(double mouseX, double mouseY);
    @Shadow private int submitButtonX;
    @Shadow private int submitButtonY;
    @Shadow private int prevButtonX;
    @Shadow private int prevButtonY;
    @Shadow private int nextButtonX;
    @Shadow private int nextButtonY;

    @Unique private final GreatSageRaceSelectionState tensuraTno$raceConfirmation = new GreatSageRaceSelectionState();
    @Unique private boolean tensuraTno$voiceOpened;

    @Inject(method = "init", at = @At("TAIL"), require = 0, remap = false)
    private void tensuraTno$startRaceVoice(CallbackInfo ci) {
        if (!GreatSageReincarnationVoice.enabled()) return;
        tensuraTno$syncRaceSelection();

        if (!tensuraTno$voiceOpened) {
            tensuraTno$voiceOpened = true;
            GreatSageReincarnationVoice.open();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$confirmRaceTwice(double mouseX, double mouseY, int button,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (!GreatSageReincarnationVoice.enabled()) return;
        tensuraTno$syncRaceSelection();
        if (button != 0 || !mouseOverSubmitButton(mouseX, mouseY)) return;

        GreatSageRaceSelectionState.Submission action = tensuraTno$raceConfirmation.requestSubmit(getSelectedIndex());
        if (action == GreatSageRaceSelectionState.Submission.PROMPT) {
            GreatSageReincarnationVoice.confirm();
        }
        if (action != GreatSageRaceSelectionState.Submission.SUBMIT) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"), require = 0)
    private void tensuraTno$resetConfirmationAfterRaceChange(double mouseX, double mouseY, int button,
                                                            CallbackInfoReturnable<Boolean> cir) {
        if (GreatSageReincarnationVoice.enabled()) {
            if (Minecraft.getInstance().screen == (Object) this && !mouseOverSubmitButton(mouseX, mouseY)
                    && tensuraTno$raceConfirmation.confirming(getSelectedIndex())) {
                tensuraTno$raceConfirmation.cancelConfirmation();
                GreatSageReincarnationVoice.cancel();
            }
            tensuraTno$syncRaceSelection();
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$keepKeyboardRaceControls(int keyCode, int scanCode, int modifiers,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (!GreatSageReincarnationVoice.enabled()) return;
        int x;
        int y;
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            x = submitButtonX;
            y = submitButtonY;
        } else if (keyCode == GLFW.GLFW_KEY_LEFT) {
            x = prevButtonX;
            y = prevButtonY;
        } else if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            x = nextButtonX;
            y = nextButtonY;
        } else {
            return;
        }

        ((ReincarnationScreen) (Object) this).mouseClicked(x + 1.0D, y + 1.0D, 0);
        cir.setReturnValue(true);
    }

    @Inject(method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At("HEAD"), require = 0)
    private void tensuraTno$trackSyncedRace(GuiGraphics graphics, float partialTick,
                                          int mouseX, int mouseY, CallbackInfo ci) {
        if (GreatSageReincarnationVoice.enabled()) {
            tensuraTno$syncRaceSelection();
            ManasRace race = getSelectedIndex() < 0 ? null : getSelectedRace();
            Boolean hard = race == null ? null : race.getDifficulty() == ManasRace.Difficulty.HARD
                    || race.getDifficulty() == ManasRace.Difficulty.EXTREME;
            if (tensuraTno$raceConfirmation.claimPathComment(hard, GreatSageReincarnationVoice.active())) {
                GreatSageReincarnationVoice.commentPath(hard);
            }
        }
    }

    @Unique
    private void tensuraTno$syncRaceSelection() {
        if (tensuraTno$raceConfirmation.selectionChanged(getSelectedIndex())) {
            GreatSageReincarnationVoice.step();
        }
    }

    @ModifyExpressionValue(method = "renderButtons",
            at = @At(value = "FIELD",
                    target = "Lio/github/manasmods/tensura/client/screen/ReincarnationScreen;submitButtonText:Lnet/minecraft/network/chat/Component;",
                    remap = false), require = 0)
    private Component tensuraTno$showConfirmationLabel(Component original) {
        return GreatSageReincarnationVoice.enabled() && tensuraTno$raceConfirmation.confirming(getSelectedIndex())
                ? Component.translatable("gui.yes") : original;
    }

    @WrapOperation(method = "mouseClicked",
            at = @At(value = "INVOKE",
                    target = "Lio/github/manasmods/tensura/menu/ReincarnationMenu;clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z",
                    ordinal = 2), require = 0)
    private boolean tensuraTno$finishAcceptedRace(ReincarnationMenu menu, Player player, int buttonId,
                                                 Operation<Boolean> original) {
        boolean accepted = original.call(menu, player, buttonId);
        if (GreatSageReincarnationVoice.enabled() && tensuraTno$raceConfirmation.submitted()) {
            if (accepted) {
                GreatSageReincarnationVoice.complete();
            } else {
                tensuraTno$raceConfirmation.submissionFailed();
            }
        }
        return accepted;
    }
}
