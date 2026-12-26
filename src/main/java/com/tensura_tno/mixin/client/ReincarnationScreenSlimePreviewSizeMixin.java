package com.tensura_tno.mixin.client;

import java.util.List;

import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.client.race.InsectPreview;
import com.tensura_tno.client.race.RaceModelPreview;
import com.tensura_tno.race.RaceModelFamily;
import com.tensura_tno.race.SculkForm;
import com.tensura_tno.race.SlimeRaceHelper;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ReincarnationScreen.class, priority = 900)
public abstract class ReincarnationScreenSlimePreviewSizeMixin {
    private static final int SLIME_PREVIEW_SCALE = 50;

    private static final int SLIME_PREVIEW_Y_OFFSET = 20;

    private static final int TARATECT_PREVIEW_SCALE = 35;

    private static final int TARATECT_PREVIEW_Y_OFFSET = 10;

    private static final ResourceLocation SMALL_LESSER_TARATECT_ID = ResourceLocation.fromNamespaceAndPath(
            "tensura_kumodesu", "small_lesser_taratect");

    @Redirect(
        method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V"
        ),
        require = 0
    )
    private void tensuraTno$resizeSlimePreview(GuiGraphics graphics, int x1, int y1, int x2, int y2,
                                                int scale, float yOffset, float mouseX, float mouseY,
                                                LivingEntity entity) {
        if (TensuraTNOCompatConfig.isRacePlayerModelsEnabled() && isSlimeRaceSelected()) {
            int adjustedY1 = y1 - SLIME_PREVIEW_Y_OFFSET;
            int adjustedY2 = y2 - SLIME_PREVIEW_Y_OFFSET;
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics, x1, adjustedY1, x2, adjustedY2,
                    SLIME_PREVIEW_SCALE, yOffset, mouseX, mouseY, entity);
        } else if (isTaratectRaceSelected()) {
            int adjustedY1 = y1 - TARATECT_PREVIEW_Y_OFFSET;
            int adjustedY2 = y2 - TARATECT_PREVIEW_Y_OFFSET;
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics, x1, adjustedY1, x2, adjustedY2,
                    TARATECT_PREVIEW_SCALE, yOffset, mouseX, mouseY, entity);
        } else {
            ManasRace selected = tensuraTno$selectedRace();
            ResourceLocation id = selected == null ? null : selected.getRegistryName();
            boolean preview = RaceModelFamily.of(id) == RaceModelFamily.WIGHT
                    || (TensuraTNOCompatConfig.isRacePlayerModelsEnabled()
                        && (InsectPreview.selected(id) != null || SculkForm.forRace(id) != null));
            RaceModelPreview.render(entity, preview ? selected : null, x2 - x1, scale, () -> InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, entity));
        }
    }

    private boolean isSlimeRaceSelected() {
        try {
            ResourceLocation id = getSelectedRaceId();
            return id != null && SlimeRaceHelper.SLIME_RACE_IDS.contains(id);
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isTaratectRaceSelected() {
        try {
            ResourceLocation id = getSelectedRaceId();
            return SMALL_LESSER_TARATECT_ID.equals(id);
        } catch (Throwable t) {
            return false;
        }
    }

    private ResourceLocation getSelectedRaceId() {
        ManasRace race = tensuraTno$selectedRace();
        return race == null ? null : race.getRegistryName();
    }

    private ManasRace tensuraTno$selectedRace() {
        ReincarnationScreen self = (ReincarnationScreen) (Object) this;
        ReincarnationMenu menu = self.getMenu();
        if (menu == null) return null;

        int index = menu.selectedManasRaceIndex.get();
        List<ManasRace> pool = menu.getRacePool();
        if (pool == null || index < 0 || index >= pool.size()) return null;

        return pool.get(index);
    }
}
