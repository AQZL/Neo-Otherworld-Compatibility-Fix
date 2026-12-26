package com.tensura_tno.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tensura_tno.network.SpiritSummonPackets;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.tensura.client.screen.templates.IScrollBar;
import io.github.manasmods.tensura.util.client.RenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

public class SpiritSummonScreen extends Screen implements IScrollBar {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/gui/skill_creation/skill_creation.png");
    private static final ResourceLocation ABILITY_BAR =
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/gui/ability_button.png");

    private static final int IMG_W = 233;
    private static final int IMG_H = 140;

    private record EntityEntry(String id, Component name, double hp, double ep, double mp,
                               int slots, double cost, boolean available) {}

    private final List<EntityEntry> allEntries = new ArrayList<>();
    private List<EntityEntry> filtered = new ArrayList<>();

    private float scrollOffset;
    private boolean scrolling;
    private int listStartIndex;

    private int selectedIndex = -1;
    private EditBox searchField;
    private String nameFilter = "";

    private int leftPos;
    private int topPos;
    private int usedCapacity;
    private int capacity;
    private int activeCount;
    private int maxSummons;
    private boolean hasCapacityData;

    private LivingEntity cachedEntity;
    private String cachedEntityId;

    private int releaseConfirmIndex = -1;

    public SpiritSummonScreen(String absorbedCsv) {
        super(Component.translatable("tensura_tno.spirit_summon.title"));
        if (absorbedCsv == null || absorbedCsv.isBlank()) return;
        if (absorbedCsv.stripLeading().startsWith("{")) {
            readSummonData(absorbedCsv);
        } else {
            readLegacyEntries(absorbedCsv);
        }
        filtered = new ArrayList<>(allEntries);
    }

    private void readSummonData(String json) {
        try {
            JsonObject data = JsonParser.parseString(json).getAsJsonObject();
            usedCapacity = data.get("usedCapacity").getAsInt();
            capacity = data.get("capacity").getAsInt();
            activeCount = data.get("activeCount").getAsInt();
            maxSummons = data.get("maxSummons").getAsInt();
            hasCapacityData = true;
            for (JsonElement element : data.getAsJsonArray("entries")) {
                try {
                    JsonObject entry = element.getAsJsonObject();
                    String id = entry.get("id").getAsString();
                    double aura = entry.get("aura").getAsDouble();
                    double magicule = entry.get("magicule").getAsDouble();

                    allEntries.add(new EntityEntry(id, getDisplayName(id), entry.get("hp").getAsDouble(),
                            aura + magicule, magicule, entry.get("slots").getAsInt(),
                            entry.get("cost").getAsDouble(), entry.get("available").getAsBoolean()));
                } catch (RuntimeException ignored) {
                }
            }
        } catch (RuntimeException ignored) {
            hasCapacityData = false;
        }
    }

    private void readLegacyEntries(String absorbedCsv) {
        for (String entry : List.of(absorbedCsv.split(","))) {
            if (entry.isBlank()) continue;

            String entityId;
            double bonusEP = 0.0;
            float hp = 20, aura = 50, magicule = 50;

            String[] parts = entry.split(":");
            if (parts.length >= 5) {
                try {
                    magicule = Float.parseFloat(parts[parts.length - 1]);
                    aura = Float.parseFloat(parts[parts.length - 2]);
                    hp = Float.parseFloat(parts[parts.length - 3]);
                    bonusEP = Double.parseDouble(parts[parts.length - 4]);

                    StringBuilder idBuilder = new StringBuilder();
                    for (int i = 0; i < parts.length - 4; i++) {
                        if (i > 0) idBuilder.append(":");
                        idBuilder.append(parts[i]);
                    }
                    entityId = idBuilder.toString();
                } catch (NumberFormatException e) {
                    entityId = entry;
                }
            } else if (parts.length == 3) {
                try {
                    bonusEP = Double.parseDouble(parts[2]);
                    entityId = parts[0] + ":" + parts[1];
                } catch (NumberFormatException e) {
                    entityId = entry;
                }
            } else {
                entityId = entry;
            }
            float ep = aura + magicule + (float) bonusEP;
            allEntries.add(new EntityEntry(entityId, getDisplayName(entityId), hp, ep, magicule,
                    -1, Double.NaN, true));
        }
    }

    private static Component getDisplayName(String entityId) {
        ResourceLocation id = ResourceLocation.tryParse(entityId);
        if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return BuiltInRegistries.ENTITY_TYPE.get(id).getDescription();
        }
        return Component.literal(entityId.substring(entityId.indexOf(':') + 1));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - IMG_W) / 2;
        this.topPos = (this.height - IMG_H) / 2;
        this.scrollOffset = 0.0F;
        this.listStartIndex = 0;

        this.searchField = new EditBox(this.font, this.leftPos + 19, this.topPos + 27, 79, 9, Component.empty());
        this.searchField.setBordered(false);
        this.searchField.setResponder(s -> {
            this.nameFilter = s;
            this.setScrollOffset(0.0F);
            this.setListStartIndex(0);
            this.updateFiltered();
        });
        this.addRenderableWidget(this.searchField);
        if (this.nameFilter != null && !this.nameFilter.isEmpty()) {
            this.searchField.setValue(this.nameFilter);
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        super.render(gfx, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;

        gfx.blit(BACKGROUND, x, y, 0, 0, IMG_W, IMG_H);
        RenderHelper.drawCenteredText(gfx, this.font, this.title, this.leftPos + 56, this.topPos + 5, 0xFFFFFF, false);
        this.searchField.render(gfx, mouseX, mouseY, partialTick);

        int lastVisible = Math.min(this.listStartIndex + getScrollBarRenderCount(), filtered.size());
        renderListRows(gfx, mouseX, mouseY, lastVisible);
        this.renderScrollBar(gfx, mouseX, mouseY);
        renderRightPanel(gfx, mouseX, mouseY, partialTick);
        renderConfirmButton(gfx, mouseX, mouseY);
    }

    private void renderListRows(GuiGraphics gfx, int mX, int mY, int lastVisible) {
        for (int i = this.listStartIndex; i < lastVisible && i < filtered.size(); i++) {
            int rx = this.leftPos + 6;
            int ry = this.topPos + 43 + (i - this.listStartIndex) * 13;
            boolean hovered = mX >= rx && mY >= ry && mX < rx + 89 && mY < ry + 13;
            boolean selected = i == this.selectedIndex;
            int vOff = (hovered || selected) ? 13 : 0;
            gfx.blit(ABILITY_BAR, rx, ry, 0.0F, (float) vOff, 89, 13, 89, 26);

            EntityEntry entry = filtered.get(i);
            MutableComponent name = entry.name.copy();
            int color = !entry.available ? 0x999999 : selected ? 0xFFFF00 : 0xFFFFFF;
            RenderHelper.drawShortenedTextWithTooltip(gfx, this.font, name, name,
                    rx, ry, 3, 3, 88, 13, mX, mY, color, true, this);
        }
    }

    private void renderRightPanel(GuiGraphics gfx, int mX, int mY, float partialTick) {
        if (selectedIndex < 0 || selectedIndex >= filtered.size()) return;
        EntityEntry sel = filtered.get(selectedIndex);
        LivingEntity entity = getOrCreateEntity(sel.id);

        if (entity != null) {
            float scale = 20.0F / Math.max(entity.getBbWidth(), entity.getBbHeight());
            scale = Math.min(scale, 18.0F);
            RenderHelper.renderEntityInInventoryFollowsMouse(gfx,
                    (float) (leftPos + 146), (float) (topPos + 4),
                    (float) (leftPos + 196), (float) (topPos + 42),
                    scale, (float) (leftPos + 171), (float) (topPos + 23), false, entity);
        }

        int px = leftPos + 125;
        int py = topPos + 48;

        drawStatBar(gfx, px, py, 90, "HP", sel.hp(), sel.hp(), 0xFFFF5050);
        py += 13;

        drawStatBar(gfx, px, py, 90, "EP", sel.ep(), sel.ep(), 0xFFFFE066);
        py += 13;

        drawStatBar(gfx, px, py, 90, "MP", sel.mp(), sel.mp(), 0xFF6699FF);
        if (hasCapacityData) {
            MutableComponent slots = sel.slots() > 0
                    ? Component.translatable("tensura_tno.spirit_summon.slots", sel.slots())
                    : Component.translatable("tensura_tno.spirit_summon.slots_unavailable");
            drawCompactText(gfx, slots, px, topPos + 87, 94,
                    sel.available() ? 0xD5E5FF : 0xFF7777, mX, mY);
            if (releaseConfirmIndex != selectedIndex) {
                drawCompactText(gfx, Component.translatable("tensura_tno.spirit_summon.summon_cost", fmt(sel.cost())),
                        px, topPos + 100, 94, 0x9BBAFF, mX, mY);
            }
        }
    }

    private void drawCompactText(GuiGraphics gfx, MutableComponent text, int x, int y, int width,
                                 int color, int mX, int mY) {
        RenderHelper.drawShortenedTextWithTooltip(gfx, this.font, text, text,
                x, y, 0, 0, width, 9, mX, mY, color, false, this);
    }

    private void drawStatBar(GuiGraphics gfx, int x, int y, int width,
                             String label, double value, double max, int barColorARGB) {
        gfx.drawString(this.font, label + ":", x, y, 0xFFFFFFFF, false);
        int barX = x + 22;
        int barW = width - 22;

        gfx.fill(barX, y, barX + barW, y + 7, 0xFF333333);

        if (max > 0) {
            int filled = (int) Math.round(barW * Math.min(1.0F, value / max));
            if (filled > 0) {
                gfx.fill(barX, y, barX + filled, y + 7, barColorARGB);
            }
        }

        String text = fmt(value);
        gfx.drawString(this.font, text, barX + 1, y - 1, 0xFFFFFFFF, true);

        RenderSystem.disableBlend();
    }

    private static String fmt(double v) {
        if (v >= 1_000_000_000.0F) return stripTrailingZero(v / 1_000_000_000.0F) + "G";
        if (v >= 1_000_000.0F)      return stripTrailingZero(v / 1_000_000.0F) + "M";
        if (v >= 1_000.0F)          return stripTrailingZero(v / 1_000.0F) + "k";
        long lv = (long) v;
        return lv == v ? String.valueOf(lv) : String.format("%.1f", v);
    }

    private static String stripTrailingZero(double v) {
        long lv = (long) v;
        return lv == v ? String.valueOf(lv) : String.format("%.1f", v);
    }

    private void renderConfirmButton(GuiGraphics gfx, int mX, int mY) {
        if (selectedIndex < 0 || selectedIndex >= filtered.size()) return;
        EntityEntry selected = filtered.get(selectedIndex);
        boolean hovered = mX >= leftPos + 162 && mX < leftPos + 182
                && mY >= topPos + 116 && mY < topPos + 136;
        if (hovered && (selected.available() || Screen.hasShiftDown())) {
            gfx.blit(BACKGROUND, leftPos + 162, topPos + 116, 0, IMG_H, 20, 20);
        }
        if (!selected.available() && !Screen.hasShiftDown()) {
            gfx.fill(leftPos + 163, topPos + 117, leftPos + 181, topPos + 135, 0x88000000);
        }

        if (releaseConfirmIndex == selectedIndex) {
            MutableComponent warn = Component.translatable("tensura_tno.spirit_summon.release_confirm")
                    .withStyle(s -> s.withColor(0xFF5555));
            drawCompactText(gfx, warn, leftPos + 125, topPos + 100, 94, 0xFF5555, mX, mY);
        }
        if (hovered) {
            if (Screen.hasShiftDown()) {
                this.setTooltipForNextRenderPass(
                        releaseConfirmIndex == selectedIndex
                                ? Component.translatable("tensura_tno.spirit_summon.release_confirm_tooltip")
                                : Component.translatable("tensura_tno.spirit_summon.release_tooltip"));
            } else {
                this.setTooltipForNextRenderPass(
                        selected.available()
                                ? Component.translatable("tensura_tno.spirit_summon.summon")
                                : unavailableReason(selected));
            }
        }
    }

    private MutableComponent unavailableReason(EntityEntry entry) {
        if (entry.slots() == 0) {
            return Component.translatable("tensura_tno.spirit_summon.target_capacity_too_high");
        }
        if (activeCount >= maxSummons) {
            return Component.translatable("tensura_tno.spirit_summon.summon_limit_reached", maxSummons);
        }
        if (usedCapacity + entry.slots() > capacity) {
            return Component.translatable("tensura_tno.spirit_summon.capacity_exceeded",
                    entry.slots(), usedCapacity, capacity);
        }
        return Component.translatable("tensura_tno.spirit_summon.unavailable");
    }

    private LivingEntity getOrCreateEntity(String entityId) {
        if (entityId.equals(cachedEntityId) && cachedEntity != null) return cachedEntity;
        try {
            ResourceLocation rl = ResourceLocation.parse(entityId);
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) return null;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
            Entity e = type.create(Minecraft.getInstance().level);
            if (e instanceof LivingEntity le) {
                cachedEntity = le;
                cachedEntityId = entityId;
                return le;
            }
        } catch (Exception ignored) {}
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (this.clickedScrollBar(x, y)) return true;
        if (!this.searchField.isHovered()) this.searchField.setFocused(false);

        if (x >= leftPos + 162 && x < leftPos + 182
                && y >= topPos + 116 && y < topPos + 136 && selectedIndex >= 0) {
            if (Screen.hasShiftDown()) {
                handleShiftClickRelease();
            } else {
                releaseConfirmIndex = -1;
                confirmSelection();
            }
            return true;
        } else {
            releaseConfirmIndex = -1;
        }

        int lastVisible = Math.min(this.listStartIndex + getScrollBarRenderCount(), filtered.size());
        for (int i = this.listStartIndex; i < lastVisible; i++) {
            int rx = this.leftPos + 6;
            int ry = this.topPos + 43 + (i - this.listStartIndex) * 13;
            if (x >= rx && y >= ry && x < rx + 89 && y < ry + 13) {
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                this.selectedIndex = i;
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double mX, double mY, double deltaX, double deltaY) {
        this.scrolledScrollBar(deltaY);
        return super.mouseScrolled(mX, mY, deltaX, deltaY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return this.draggedScrollBar(mouseY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchField.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (this.searchField.isFocused() && this.searchField.isVisible() && keyCode != 256) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void updateFiltered() {
        if (nameFilter != null && !nameFilter.isEmpty() && !nameFilter.isBlank()) {
            Predicate<EntityEntry> pred = e -> e.name.getString().toLowerCase().contains(nameFilter.toLowerCase());
            filtered = new ArrayList<>(allEntries.stream().filter(pred).toList());
        } else {
            filtered = new ArrayList<>(allEntries);
        }
        selectedIndex = -1;
        releaseConfirmIndex = -1;
        this.scrolledScrollBar(0.0);
    }

    private void confirmSelection() {
        if (selectedIndex >= 0 && selectedIndex < filtered.size() && filtered.get(selectedIndex).available()) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            NetworkManager.sendToServer(
                    new SpiritSummonPackets.SelectEntityPayload(filtered.get(selectedIndex).id));
            this.onClose();
        }
    }

    private void handleShiftClickRelease() {
        if (selectedIndex < 0 || selectedIndex >= filtered.size()) return;
        if (releaseConfirmIndex == selectedIndex) {
            String entityId = filtered.get(selectedIndex).id;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK, 0.8F));
            NetworkManager.sendToServer(new SpiritSummonPackets.ReleaseEntityPayload(entityId));

            allEntries.removeIf(e -> e.id.equals(entityId));
            updateFiltered();
            releaseConfirmIndex = -1;
        } else {
            releaseConfirmIndex = selectedIndex;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.6F));
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override public int getScrollBarX() { return this.leftPos + 98; }
    @Override public int getScrollBarY() { return this.topPos + 43; }
    @Override public int getScrollBarTotalSpace() { return 91; }
    @Override public int getScrollBarListSize() { return this.filtered.size(); }
    @Override public int getScrollBarRenderCount() { return 7; }
    @Override public float getScrollOffset() { return this.scrollOffset; }
    @Override public void setScrollOffset(float v) { this.scrollOffset = v; }
    @Override public boolean isScrolling() { return this.scrolling; }
    @Override public void setScrolling(boolean v) { this.scrolling = v; }
    public int getListStartIndex() { return this.listStartIndex; }
    @Override public void setListStartIndex(int v) { this.listStartIndex = v; }
}
