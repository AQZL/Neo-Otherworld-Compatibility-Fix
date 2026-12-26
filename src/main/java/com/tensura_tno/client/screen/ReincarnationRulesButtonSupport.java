package com.tensura_tno.client.screen;

import com.tensura_tno.mixin.client.ReincarnationMenuAccessor;
import com.tensura_tno.network.RimuruModePackets;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Map;
import java.util.WeakHashMap;

public final class ReincarnationRulesButtonSupport {
    public static final int SIZE = 16;
    private static final Map<ReincarnationMenu, Boolean> RESET_ORIGINS = new WeakHashMap<>();

    private ReincarnationRulesButtonSupport() { }

    public static boolean captureResetOrigin(ReincarnationMenu menu) {
        if (menu == null) return false;

        boolean fromReset = Boolean.TRUE.equals(RESET_ORIGINS.get(menu))
                || RimuruModePackets.clientNextMenuFromCharacterResetForRules;
        RimuruModePackets.clientNextMenuFromCharacterResetForRules = false;
        RESET_ORIGINS.put(menu, fromReset);
        return fromReset;
    }

    public static boolean shouldShow(Minecraft mc, ReincarnationMenu menu, boolean fromReset) {
        if (mc.player == null || (!mc.hasSingleplayerServer() && mc.player.getPermissionLevel() < 2)) {
            return false;
        }
        return menu != null && !menu.isChangeRaceOnly() && !fromReset
                && menu instanceof ReincarnationMenuAccessor accessor
                && accessor.tensuraTno$getRacePoolType() == 0;
    }

    public static void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        int u = contains(x, y, mouseX, mouseY) ? 2 : 20;
        graphics.blit(ReincarnationRulesScreen.RULES_TEXTURE, x, y, u, 168, SIZE, SIZE);
    }

    public static boolean contains(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }
}
