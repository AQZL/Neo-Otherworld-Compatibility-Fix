package com.tensura_tno.client.screen;

import java.util.UUID;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.network.ContractLittleFoxPackets;
import com.tensura_tno.registry.TensuraTNOEntities;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.client.RenderHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class ContractLittleFoxScreen extends Screen {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/gui/contract_little_fox.png");
    private static final ResourceLocation ABILITY_BAR =
            ResourceLocation.fromNamespaceAndPath("tensura", "textures/gui/ability_button.png");

    private static final int IMG_W = 233;
    private static final int IMG_H = 140;

    private static final int BUTTON_SIZE = 20;

    private static final int CLICK_COOLDOWN_TICKS = 60;

    private static final int STATE_NONE = 0;
    private static final int STATE_ALIVE = 1;
    private static final int STATE_RECALLED = 2;

    private ContractLittleFoxPackets.OpenPanelPayload initial;

    private int leftPos;
    private int topPos;

    private long cooldownBaselineGameTime;

    private record ListEntry(String id, Component name) {}
    private final java.util.List<ListEntry> entries = java.util.List.of(
            new ListEntry("tensura_tno:fox_spirit",
                    Component.translatable("entity.tensura_tno.fox_spirit"))
    );

    private int selectedIndex = 0;

    private FoxSpiritEntity previewFox;

    private boolean foxPreviouslyFound = false;

    private long foxDeathDetectedGameTime = -1L;

    private static final int CLIENT_DEATH_COOLDOWN_SECONDS = 60;

    private static long buttonClickGameTime = -1L;

    private long payloadTrustUntilGameTime = -1L;
    private static final int PAYLOAD_TRUST_TICKS = 10;

    public ContractLittleFoxScreen(ContractLittleFoxPackets.OpenPanelPayload initial) {
        super(Component.translatable("tensura_tno.contract_little_fox.title"));
        this.initial = initial;
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        this.payloadTrustUntilGameTime = now + PAYLOAD_TRUST_TICKS;
    }

    public void updatePayload(ContractLittleFoxPackets.OpenPanelPayload newPayload) {
        this.initial = newPayload;
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        this.cooldownBaselineGameTime = now;
        this.foxPreviouslyFound = false;
        this.foxDeathDetectedGameTime = -1L;
        this.payloadTrustUntilGameTime = now + PAYLOAD_TRUST_TICKS;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - IMG_W) / 2;
        this.topPos = (this.height - IMG_H) / 2;
        Minecraft mc = Minecraft.getInstance();
        this.cooldownBaselineGameTime = mc.level != null ? mc.level.getGameTime() : 0L;
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        super.render(gfx, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;

        gfx.blit(BACKGROUND, x, y, 0, 0, IMG_W, IMG_H);
        RenderHelper.drawCenteredText(gfx, this.font, this.title,
                this.leftPos + 56, this.topPos + 5, 0xFFFFFF, false);

        renderListRows(gfx, mouseX, mouseY);
        renderToggleButton(gfx, mouseX, mouseY);
        renderFoxPreview(gfx);
        renderStatPanel(gfx);
    }

    private void renderListRows(GuiGraphics gfx, int mX, int mY) {
        for (int i = 0; i < entries.size(); i++) {
            int rx = this.leftPos + 6;
            int ry = this.topPos + 43 + i * 13;
            boolean hovered = mX >= rx && mY >= ry && mX < rx + 89 && mY < ry + 13;
            boolean selected = i == this.selectedIndex;
            int vOff = (hovered || selected) ? 13 : 0;
            gfx.blit(ABILITY_BAR, rx, ry, 0.0F, (float) vOff, 89, 13, 89, 26);

            ListEntry entry = entries.get(i);
            MutableComponent name = (MutableComponent) entry.name;
            int color = selected ? 0xFFFF00 : 0xFFFFFF;
            RenderHelper.drawShortenedTextWithTooltip(gfx, this.font, name, name,
                    rx, ry, 3, 3, 88, 13, mX, mY, color, true, this);
        }
    }

    private void renderFoxPreview(GuiGraphics gfx) {
        LivingEntity entity = getOrCreatePreviewFox();
        if (entity == null) return;

        entity.setYBodyRot(150.0F);
        entity.setYRot(150.0F);
        entity.setXRot(0.0F);

        float scale = 20.0F / Math.max(entity.getBbWidth(), entity.getBbHeight());
        scale = Math.min(scale, 18.0F);
        RenderHelper.renderEntityInInventoryFollowsMouse(gfx,
                (float) (leftPos + 146), (float) (topPos + 4),
                (float) (leftPos + 196), (float) (topPos + 42),
                scale,
                (float) (leftPos + 168), (float) (topPos + 23),
                false, entity);
    }

    private LivingEntity getOrCreatePreviewFox() {
        if (this.previewFox != null) return this.previewFox;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        try {
            this.previewFox = TensuraTNOEntities.FOX_SPIRIT.get().create(mc.level);
        } catch (Exception ignored) {
            this.previewFox = null;
        }
        return this.previewFox;
    }

    private int getButtonX() { return this.leftPos + 162; }
    private int getButtonY() { return this.topPos + 116; }

    private void renderToggleButton(GuiGraphics gfx, int mX, int mY) {
        int bx = getButtonX();
        int by = getButtonY();
        boolean hovered = mX >= bx && mX < bx + BUTTON_SIZE
                       && mY >= by && mY < by + BUTTON_SIZE;

        boolean onCooldown = isButtonOnCooldown();

        if (hovered && !onCooldown) {
            gfx.blit(BACKGROUND, bx, by, 0, IMG_H, BUTTON_SIZE, BUTTON_SIZE);
        }

        if (onCooldown) {
            gfx.fill(bx, by, bx + BUTTON_SIZE, by + BUTTON_SIZE, 0x80000000);
        }

        if (hovered) {
            Component tooltip = isFoxAlive()
                    ? Component.translatable("tensura_tno.contract_little_fox.recall")
                    : Component.translatable("tensura_tno.contract_little_fox.summon");
            this.setTooltipForNextRenderPass(tooltip);
        }
    }

    private boolean isButtonOnCooldown() {
        if (this.buttonClickGameTime < 0L) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        long elapsed = mc.level.getGameTime() - this.buttonClickGameTime;
        return elapsed < CLICK_COOLDOWN_TICKS;
    }

    private boolean isFoxAlive() {
        return getCurrentState() == STATE_ALIVE;
    }

    private boolean canSummon() {
        return getCurrentState() != STATE_ALIVE && getLiveCooldownSeconds() <= 0;
    }

    private int getCurrentState() {
        if (this.initial.state() == STATE_ALIVE) {
            FoxSpiritEntity fox = findLocalFox();
            if (fox != null) {
                this.foxPreviouslyFound = true;
                return STATE_ALIVE;
            }

            if (!foxPreviouslyFound) return STATE_ALIVE;
            if (this.foxDeathDetectedGameTime < 0L) {
                Minecraft mc = Minecraft.getInstance();
                this.foxDeathDetectedGameTime = mc.level != null
                        ? mc.level.getGameTime() : this.cooldownBaselineGameTime;
            }
            return STATE_NONE;
        }
        return this.initial.state();
    }

    private void renderStatPanel(GuiGraphics gfx) {
        int px = this.leftPos + 125;
        int py = this.topPos + 48;

        Component title;
        int cd = getLiveCooldownSeconds();
        if (cd > 0) {
            title = Component.translatable("tensura_tno.contract_little_fox.status.cooldown", cd)
                    .withStyle(ChatFormatting.RED);
        } else {
            title = switch (getCurrentState()) {
                case STATE_ALIVE -> Component.translatable("tensura_tno.contract_little_fox.status.alive")
                        .withStyle(ChatFormatting.GREEN);
                case STATE_RECALLED -> Component.translatable("tensura_tno.contract_little_fox.status.recalled")
                        .withStyle(ChatFormatting.AQUA);
                default -> Component.translatable("tensura_tno.contract_little_fox.status.none")
                        .withStyle(ChatFormatting.GRAY);
            };
        }
        gfx.drawString(this.font, title, px, py, 0xFFFFFF, false);

        Stats s = readDisplayStats();

        drawStatBar(gfx, px, py + 12, 90, "HP",  s.hp,    s.maxHp,    0xFFFF5050);
        drawStatBar(gfx, px, py + 26, 90, "EP",  s.ep(),  s.maxEp(),  0xFFFFE066);
        drawStatBar(gfx, px, py + 40, 90, "MP",  s.mp,    s.maxMp,    0xFF6699FF);

        if (getCurrentState() == STATE_ALIVE) {
            FoxSpiritEntity fox = findLocalFox();
            if (fox != null) {
                IExistence ex = TensuraStorages.getExistenceFrom(fox);
                drawStatBar(gfx, px, py + 54, 90, "SHP",
                        (float) ex.getSpiritualHealth(),
                        (float) fox.getAttributeValue(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_SPIRITUAL_HEALTH),
                        0xFFA875FF);
            }
        }
    }

    private Stats readDisplayStats() {
        if (getCurrentState() == STATE_ALIVE) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getGameTime() < this.payloadTrustUntilGameTime) {
                return new Stats(
                        initial.foxHp(), initial.foxMaxHp(),
                        initial.foxAura(), initial.foxMaxAura(),
                        initial.foxMagic(), initial.foxMaxMagic()
                );
            }
            FoxSpiritEntity fox = findLocalFox();
            if (fox != null) {
                IExistence ex = TensuraStorages.getExistenceFrom(fox);
                return new Stats(
                        fox.getHealth(), fox.getMaxHealth(),
                        (float) ex.getAura(), (float) EnergyHelper.getBaseMaxAura(fox),
                        (float) ex.getMagicule(), (float) EnergyHelper.getBaseMaxMagicule(fox)
                );
            }
            return new Stats(initial.foxHp(), initial.foxMaxHp(), initial.foxAura(), initial.foxMaxAura(),
                    initial.foxMagic(), initial.foxMaxMagic());
        }
        if (getCurrentState() == STATE_RECALLED) {
            float hp = initial.foxHp();
            float maxHp = initial.foxMaxHp();
            float aura = initial.foxAura();
            float maxAura = initial.foxMaxAura();
            float magic = initial.foxMagic();
            float maxMagic = initial.foxMaxMagic();
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                long elapsed = mc.level.getGameTime() - this.cooldownBaselineGameTime;
                float secondsSinceOpen = elapsed / 20.0F;
                float regenRate = 0.02F * secondsSinceOpen;
                if (hp < maxHp) hp = Math.min(maxHp, hp + maxHp * regenRate);
                if (aura < maxAura) aura = Math.min(maxAura, aura + maxAura * regenRate);
                if (magic < maxMagic) magic = Math.min(maxMagic, magic + maxMagic * regenRate);
            }
            return new Stats(hp, maxHp, aura, maxAura, magic, maxMagic);
        }

        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return new Stats(
                    initial.foxHp(), initial.foxMaxHp(),
                    initial.foxAura(), initial.foxMaxAura(),
                    initial.foxMagic(), initial.foxMaxMagic()
            );
        }
        IExistence pe = TensuraStorages.getExistenceFrom(p);
        return new Stats(
                p.getHealth() * 0.5F, p.getMaxHealth() * 0.5F,
                (float) pe.getAura() * 0.5F, (float) EnergyHelper.getBaseMaxAura(p) * 0.5F,
                (float) pe.getMagicule() * 0.5F, (float) EnergyHelper.getBaseMaxMagicule(p) * 0.5F
        );
    }

    private void drawStatBar(GuiGraphics gfx, int x, int y, int width,
                             String label, float value, float max, int barColorARGB) {
        gfx.drawString(this.font, label + ":", x, y, 0xFFFFFFFF, false);
        int barX = x + 22;
        int barY = y;
        int barW = width - 22;

        gfx.fill(barX, barY, barX + barW, barY + 7, 0xFF333333);

        if (max > 0) {
            int filled = (int) Math.round(barW * Math.min(1.0F, value / max));
            if (filled > 0) {
                gfx.fill(barX, barY, barX + filled, barY + 7, barColorARGB);
            }
        }

        String text = String.format("%s / %s", fmt(value), fmt(max));
        gfx.drawString(this.font, text, barX + 1, barY - 1, 0xFFFFFFFF, true);

        RenderSystem.disableBlend();
    }

    private static String fmt(float v) {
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

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int bx = getButtonX();
        int by = getButtonY();

        if (button == 0
                && x >= bx && y >= by
                && x < bx + BUTTON_SIZE && y < by + BUTTON_SIZE
                && !isButtonOnCooldown()) {
            if (isFoxAlive()) {
                sendAction(ContractLittleFoxPackets.ActionPayload.RECALL);
                startButtonCooldown();
                return true;
            } else if (canSummon()) {
                sendAction(ContractLittleFoxPackets.ActionPayload.SUMMON);
                startButtonCooldown();
                return true;
            }
        }

        for (int i = 0; i < entries.size(); i++) {
            int rx = this.leftPos + 6;
            int ry = this.topPos + 43 + i * 13;
            if (x >= rx && y >= ry && x < rx + 89 && y < ry + 13) {
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                this.selectedIndex = i;
                return true;
            }
        }

        return super.mouseClicked(x, y, button);
    }

    private void startButtonCooldown() {
        Minecraft mc = Minecraft.getInstance();
        this.buttonClickGameTime = mc.level != null ? mc.level.getGameTime() : 0L;
    }

    private void sendAction(int action) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        NetworkManager.sendToServer(new ContractLittleFoxPackets.ActionPayload(action));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int getLiveCooldownSeconds() {
        if (this.foxDeathDetectedGameTime >= 0L) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return CLIENT_DEATH_COOLDOWN_SECONDS;
            long elapsed = mc.level.getGameTime() - this.foxDeathDetectedGameTime;
            int elapsedSec = (int) (elapsed / 20L);
            return Math.max(0, CLIENT_DEATH_COOLDOWN_SECONDS - elapsedSec);
        }
        int start = this.initial.summonCooldownSeconds();
        if (start <= 0) {
            return 0;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return start;
        }
        long elapsedTicks = mc.level.getGameTime() - this.cooldownBaselineGameTime;
        int elapsedSec = (int) (elapsedTicks / 20L);
        return Math.max(0, start - elapsedSec);
    }

    private FoxSpiritEntity findLocalFox() {
        UUID id = initial.foxUuid();
        if (id == null || (id.getMostSignificantBits() == 0 && id.getLeastSignificantBits() == 0)) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof FoxSpiritEntity fox && fox.getUUID().equals(id)) return fox;
        }
        return null;
    }

    private record Stats(float hp, float maxHp,
                         float aura, float maxAura,
                         float mp, float maxMp) {
        float ep() { return aura + mp; }
        float maxEp() { return maxAura + maxMp; }
    }
}
