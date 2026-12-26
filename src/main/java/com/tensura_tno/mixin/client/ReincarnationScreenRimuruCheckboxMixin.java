package com.tensura_tno.mixin.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.network.RimuruModePackets;
import com.tensura_tno.race.SlimeRaceHelper;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ReincarnationScreen.class, priority = 900)
public abstract class ReincarnationScreenRimuruCheckboxMixin {
    @Unique private static final int TENSURA_TNO$BOX_X = 162;
    @Unique private static final int TENSURA_TNO$BOX_Y = 150;
    @Unique private static final int TENSURA_TNO$BOX_SIZE = 10;

    @Unique private boolean tensuraTno$rimuruChecked = false;

    @Unique private boolean tensuraTno$rimuruInitialized = false;

    @Unique private boolean tensuraTno$fromCharacterReset = false;

    @Inject(
        method = "init",
        at = @At("TAIL"),
        require = 0,
        remap = false
    )
    private void tensuraTno$captureCharacterResetFlag(CallbackInfo ci) {
        if (tensuraTno$rimuruInitialized) return;
        tensuraTno$rimuruInitialized = true;
        try {
            NetworkManager.sendToServer(new RimuruModePackets.SetRimuruPendingPayload(false));
        } catch (Throwable t) {
            com.tensura_tno.TensuraTNOMod.LOGGER.warn(
                    "[TensuraTNO] Failed to clear Rimuru-mode pending selection: {}", t.toString());
        }

        tensuraTno$fromCharacterReset =
                com.tensura_tno.network.RimuruModePackets.clientNextMenuFromCharacterReset;
        com.tensura_tno.network.RimuruModePackets.clientNextMenuFromCharacterReset = false;
    }

    @Inject(
        method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
        at = @At("TAIL"),
        require = 0
    )
    private void tensuraTno$renderRimuruCheckbox(GuiGraphics graphics, float partialTick,
                                                   int mouseX, int mouseY, CallbackInfo ci) {
        if (!tensuraTno$shouldShowCheckbox()) return;

        int x = tensuraTno$boxScreenX();
        int y = tensuraTno$boxScreenY();

        graphics.fill(x, y, x + TENSURA_TNO$BOX_SIZE, y + TENSURA_TNO$BOX_SIZE, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + TENSURA_TNO$BOX_SIZE - 1, y + TENSURA_TNO$BOX_SIZE - 1,
                0xFF555555);

        if (tensuraTno$mouseOverBox(mouseX, mouseY)) {
            graphics.renderOutline(x, y, TENSURA_TNO$BOX_SIZE, TENSURA_TNO$BOX_SIZE, 0xFF80E0FF);
        }

        if (tensuraTno$rimuruChecked) {
            graphics.fill(x + 2, y + 5, x + 4, y + 7, 0xFFFFFFFF);

            graphics.fill(x + 4, y + 6, x + 8, y + 8, 0xFFFFFFFF);
            graphics.fill(x + 5, y + 4, x + 8, y + 6, 0xFFFFFFFF);
            graphics.fill(x + 6, y + 2, x + 8, y + 4, 0xFFFFFFFF);
        }

        if (tensuraTno$mouseOverBox(mouseX, mouseY)) {
            graphics.renderTooltip(
                    net.minecraft.client.Minecraft.getInstance().font,
                    Component.translatable("tensura_tno.reincarnation.rimuru_mode"),
                    mouseX, mouseY);
        }
    }

    @Inject(
        method = "mouseClicked",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void tensuraTno$onCheckboxClicked(double mouseX, double mouseY, int button,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) return;
        if (!tensuraTno$shouldShowCheckbox()) return;
        if (!tensuraTno$mouseOverBox((int) mouseX, (int) mouseY)) return;

        tensuraTno$rimuruChecked = !tensuraTno$rimuruChecked;

        try {
            NetworkManager.sendToServer(new RimuruModePackets.SetRimuruPendingPayload(
                    tensuraTno$rimuruChecked));
        } catch (Throwable t) {
            com.tensura_tno.TensuraTNOMod.LOGGER.warn(
                    "[TensuraTNO] Failed to send Rimuru-mode pending packet: {}", t.toString());
        }

        cir.setReturnValue(true);
    }

    @Unique
    private boolean tensuraTno$shouldShowCheckbox() {
        try {
            net.minecraft.client.Minecraft mc0 = net.minecraft.client.Minecraft.getInstance();
            boolean integratedHost = mc0 != null && mc0.hasSingleplayerServer();
            if (!integratedHost
                    && !com.tensura_tno.network.RimuruModePackets.isClientCheckboxEnabled()) {
                return false;
            }

            ReincarnationScreen self = (ReincarnationScreen) (Object) this;
            ReincarnationMenu menu = self.getMenu();
            if (menu == null) return false;

            if (menu.isChangeRaceOnly()) return false;

            if (tensuraTno$fromCharacterReset) return false;

            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return false;
            try {
                if (mc.level.getGameRules().getBoolean(
                        io.github.manasmods.tensura.world.TensuraGameRules.RIMURU_MODE)) {
                    return false;
                }
            } catch (Throwable ignored) {}

            int index = menu.selectedManasRaceIndex.get();
            List<ManasRace> pool = menu.getRacePool();
            if (pool == null || index < 0 || index >= pool.size()) return false;

            ManasRace race = pool.get(index);
            if (race == null) return false;
            ResourceLocation id = race.getRegistryName();
            return id != null && SlimeRaceHelper.SLIME_RACE_IDS.contains(id);
        } catch (Throwable t) {
            return false;
        }
    }

    @Unique
    private int tensuraTno$boxScreenX() {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        return self.getGuiLeft() + TENSURA_TNO$BOX_X;
    }

    @Unique
    private int tensuraTno$boxScreenY() {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        return self.getGuiTop() + TENSURA_TNO$BOX_Y;
    }

    @Unique
    private boolean tensuraTno$mouseOverBox(int mouseX, int mouseY) {
        int x = tensuraTno$boxScreenX();
        int y = tensuraTno$boxScreenY();
        return mouseX >= x && mouseX < x + TENSURA_TNO$BOX_SIZE
                && mouseY >= y && mouseY < y + TENSURA_TNO$BOX_SIZE;
    }
}
