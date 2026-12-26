package com.tensura_tno.mixin.client;

import com.tensura_tno.client.screen.ReincarnationRulesButtonSupport;
import com.tensura_tno.client.screen.ReincarnationRulesScreen;

import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ReincarnationScreen.class, priority = 900)
public abstract class ReincarnationScreenRulesButtonMixin {
    @Unique private static final int TENSURA_TNO$RULE_BUTTON_X = 131;
    @Unique private static final int TENSURA_TNO$RULE_BUTTON_Y = 4;

    @Unique private boolean tensuraTno$fromCharacterReset = false;

    @Inject(
        method = "init",
        at = @At("TAIL"),
        require = 0,
        remap = false
    )
    private void tensuraTno$captureCharacterResetFlag(CallbackInfo ci) {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        tensuraTno$fromCharacterReset = ReincarnationRulesButtonSupport.captureResetOrigin(self.getMenu());
    }

    @Inject(
        method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
        at = @At("TAIL"),
        require = 0
    )
    private void tensuraTno$renderRulesButton(GuiGraphics graphics, float partialTick,
                                               int mouseX, int mouseY, CallbackInfo ci) {
        if (!tensuraTno$shouldShowRulesButton()) {
            return;
        }

        ReincarnationRulesButtonSupport.render(graphics,
                tensuraTno$buttonScreenX(), tensuraTno$buttonScreenY(), mouseX, mouseY);
    }

    @Inject(
        method = "mouseClicked",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void tensuraTno$openRulesScreen(double mouseX, double mouseY, int button,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (button != 0 || !tensuraTno$mouseOverRulesButton(mouseX, mouseY)) {
            return;
        }

        ReincarnationRulesScreen.prepareOpenFromReincarnationScreen();
        Minecraft.getInstance().setScreen(new ReincarnationRulesScreen((Screen) (Object) this));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        cir.setReturnValue(true);
    }

    @Unique
    private int tensuraTno$buttonScreenX() {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        return self.getGuiLeft() + TENSURA_TNO$RULE_BUTTON_X;
    }

    @Unique
    private int tensuraTno$buttonScreenY() {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        return self.getGuiTop() + TENSURA_TNO$RULE_BUTTON_Y;
    }

    @Unique
    private boolean tensuraTno$mouseOverRulesButton(double mouseX, double mouseY) {
        if (!tensuraTno$shouldShowRulesButton()) {
            return false;
        }
        int x = tensuraTno$buttonScreenX();
        int y = tensuraTno$buttonScreenY();
        return ReincarnationRulesButtonSupport.contains(x, y, mouseX, mouseY);
    }

    @Unique
    private boolean tensuraTno$shouldShowRulesButton() {
        try {
            Minecraft mc = Minecraft.getInstance();
            ReincarnationScreen self = (ReincarnationScreen) (Object) this;
            ReincarnationMenu menu = self.getMenu();
            return ReincarnationRulesButtonSupport.shouldShow(mc, menu, tensuraTno$fromCharacterReset);
        } catch (Throwable t) {
            return false;
        }
    }
}
