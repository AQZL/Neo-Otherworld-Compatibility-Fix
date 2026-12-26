package com.tensura_tno.client.ftb;

import com.mojang.datafixers.util.Pair;
import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextBox;
import dev.ftb.mods.ftblibrary.ui.TextField;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.WidgetType;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractThreePanelScreen;
import dev.ftb.mods.ftblibrary.util.SearchTerms;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class SkillSelectionScreen extends AbstractThreePanelScreen<Panel> {
    private static final int COLUMNS = 9;
    private static final int CELL_SIZE = 18;
    private final SkillSelectionConfig config;
    private final ConfigCallback callback;
    private final List<SkillResource> resources;
    private final TextField selectedLabel;
    private final TextBox searchBox;
    private SkillResource selected;
    private int searchDelay;
    private boolean finished;

    SkillSelectionScreen(SkillSelectionConfig config, ConfigCallback callback) {
        this.config = config;
        this.callback = callback;
        resources = List.copyOf(config.getSkills());
        selectedLabel = new TextField(topPanel);
        searchBox = new TextBox(topPanel) {
            @Override
            public void onTextChanged() {
                searchDelay = 2;
            }
        };
        searchBox.ghostText = Component.translatable("gui.search_box").getString();
        scrollBar.setCanAlwaysScroll(true);
        scrollBar.setScrollStep(CELL_SIZE);
        select(config.getResource());
    }

    @Override
    public boolean onInit() {
        setSize(19 + COLUMNS * CELL_SIZE, 170);
        return true;
    }

    @Override
    public void onPostInit() {
        searchBox.setFocused(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (searchDelay > 0 && --searchDelay == 0) {
            mainPanel.refreshWidgets();
            scrollBar.setValue(0);
            mainPanel.setScrollY(0);
        }
    }

    @Override protected int getTopPanelHeight() { return 48; }
    @Override protected Pair<Integer, Integer> mainPanelInset() { return Pair.of(2, 2); }
    @Override protected Panel createMainPanel() { return new SkillGrid(); }
    @Override protected Panel createTopPanel() { return new HeaderPanel(); }

    @Override
    public boolean keyPressed(Key key) {
        if (key.esc()) {
            doCancel();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public void onBack() { doCancel(); }

    @Override
    protected void doCancel() {
        if (!finished) {
            finished = true;
            callback.save(false);
        }
    }

    @Override
    protected void doAccept() {
        if (!finished) {
            finished = true;
            callback.save(config.setResource(selected));
        }
    }

    private void select(SkillResource skill) {
        selected = skill;
        selectedLabel.setText(skill.isEmpty()
                ? Component.translatable("ftblibrary.gui.no_selection") : skill.getName());
    }

    private final class HeaderPanel extends TopPanel {
        @Override
        public void addWidgets() {
            add(selectedLabel);
            add(searchBox);
        }

        @Override
        public void alignWidgets() {
            selectedLabel.setPosAndSize(25, 6, width - 30, 12);
            selectedLabel.setMaxWidth(selectedLabel.width).setTrim().showTooltipForLongText();
            searchBox.setPosAndSize(5, 26, width - 10, 16);
        }

        @Override
        public void drawBackground(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
            super.drawBackground(graphics, theme, x, y, w, h);
            selected.getIcon().draw(graphics, x + 5, y + 4, 16, 16);
        }
    }

    private final class SkillGrid extends Panel {
        private SkillGrid() {
            super(SkillSelectionScreen.this);
        }

        @Override
        public void addWidgets() {
            SearchTerms terms = SearchTerms.parse(searchBox.getText());
            for (SkillResource skill : resources) {
                if (skill.matches(terms)) add(new SkillButton(this, skill));
            }
        }

        private int columns() {
            return Math.max(1, Math.min(COLUMNS, width / CELL_SIZE));
        }

        @Override
        public void alignWidgets() {
            int columns = columns();
            int index = 0;
            for (Widget widget : widgets) {
                widget.setPosAndSize(index % columns * CELL_SIZE, index / columns * CELL_SIZE,
                        CELL_SIZE, CELL_SIZE);
                index++;
            }
        }

        @Override
        public int getContentHeight() {
            return (widgets.size() + columns() - 1) / columns() * CELL_SIZE;
        }
    }

    private final class SkillButton extends Button {
        private final SkillResource skill;

        private SkillButton(Panel parent, SkillResource skill) {
            super(parent, skill.getName(), skill.getIcon());
            this.skill = skill;
        }

        @Override
        public void onClicked(MouseButton button) {
            if (button.isLeft()) {
                playClickSound();
                select(skill);
            }
        }

        @Override
        public boolean mouseDoubleClicked(MouseButton button) {
            if (button.isLeft() && isMouseOver()) {
                select(skill);
                doAccept();
                return true;
            }
            return false;
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(skill.getName());
            list.add(Component.literal(skill.stack()).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public void drawBackground(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
            theme.drawSlot(graphics, x, y, w, h, WidgetType.NORMAL);
            if (isMouseOver()) Color4I.WHITE.withAlpha(30).draw(graphics, x + 1, y + 1, w - 2, h - 2);
            if (skill.stack().equals(selected.stack())) {
                GuiHelper.drawHollowRect(graphics, x, y, w, h, Color4I.rgb(0xFFE080), false);
            }
        }

        @Override
        public void drawIcon(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
            super.drawIcon(graphics, theme, x + 1, y + 1, w - 2, h - 2);
        }
    }
}
