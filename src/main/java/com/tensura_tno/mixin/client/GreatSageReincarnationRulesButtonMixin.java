package com.tensura_tno.mixin.client;

import com.tensura_tno.client.screen.GreatSageRulesButtonState;
import com.tensura_tno.client.screen.ReincarnationRulesButtonSupport;
import com.tensura_tno.client.screen.ReincarnationRulesScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.ReincarnationScene", remap = false)
public abstract class GreatSageReincarnationRulesButtonMixin {
    @Shadow @Final private boolean preview;
    @Shadow @Final private List<String> canon;
    @Shadow private boolean awaiting;

    @Unique private final GreatSageRulesButtonState tensuraTno$rulesState = new GreatSageRulesButtonState();
    @Unique private ReincarnationMenu tensuraTno$rulesMenu;
    @Unique private boolean tensuraTno$rulesFromReset;

    @Inject(method = "enter(Ldev/dedek/greatsage/client/ReincarnationScene$Act;)V", at = @At("TAIL"), require = 0)
    private void tensuraTno$trackRacePhase(@Coerce Object phase, CallbackInfo ci) {
        tensuraTno$rulesState.enter(phase);
    }

    @Inject(method = "init()V", at = @At("HEAD"), require = 0)
    private void tensuraTno$initRulesButton(CallbackInfo ci) {
        tensuraTno$rulesState.init();
        Minecraft mc = Minecraft.getInstance();
        if (!preview && canon == null && tensuraTno$rulesMenu == null && mc.player != null
                && mc.player.containerMenu instanceof ReincarnationMenu menu) {
            tensuraTno$rulesMenu = menu;
            tensuraTno$rulesFromReset = ReincarnationRulesButtonSupport.captureResetOrigin(menu);
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("TAIL"), require = 0)
    private void tensuraTno$renderRulesButton(GuiGraphics graphics, int mouseX, int mouseY,
                                             float partialTick, CallbackInfo ci) {
        if (tensuraTno$showRulesButton()) {
            ReincarnationRulesButtonSupport.render(graphics, tensuraTno$rulesButtonX(),
                    GreatSageRulesButtonState.MARGIN, mouseX, mouseY);
        }
    }

    @Inject(method = "mouseClicked(DDI)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$openRules(double mouseX, double mouseY, int button,
                                     CallbackInfoReturnable<Boolean> cir) {
        tensuraTno$rulesState.mousePressed();
        if (!tensuraTno$showRulesButton()
                || !ReincarnationRulesButtonSupport.contains(tensuraTno$rulesButtonX(),
                        GreatSageRulesButtonState.MARGIN, mouseX, mouseY)) return;

        tensuraTno$rulesState.ignoreButtonRelease(button);
        cir.setReturnValue(true);
        if (button != 0) return;

        tensuraTno$rulesState.openRules();
        Minecraft mc = Minecraft.getInstance();

        mc.setScreen(new ReincarnationRulesScreen((Screen) (Object) this));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Inject(method = "mouseReleased(DDI)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void tensuraTno$consumeSettingsReturnRelease(double mouseX, double mouseY, int button,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (tensuraTno$rulesState.consumeRelease(button)) cir.setReturnValue(true);
    }

    @Unique
    private int tensuraTno$rulesButtonX() {
        return GreatSageRulesButtonState.buttonX(((Screen) (Object) this).width);
    }

    @Unique
    private boolean tensuraTno$showRulesButton() {
        Minecraft mc = Minecraft.getInstance();
        return tensuraTno$rulesState.canOpen(preview, canon != null, awaiting)
                && mc.player != null && mc.player.containerMenu == tensuraTno$rulesMenu
                && ReincarnationRulesButtonSupport.shouldShow(mc, tensuraTno$rulesMenu, tensuraTno$rulesFromReset);
    }
}
