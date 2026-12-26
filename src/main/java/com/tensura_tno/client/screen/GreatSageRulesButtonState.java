package com.tensura_tno.client.screen;

public final class GreatSageRulesButtonState {
    public static final int MARGIN = 8;
    private boolean choosingRace;
    private boolean openingRules;
    private int ignoredReleaseButton = -1;

    public void enter(Object phase) {
        choosingRace = phase instanceof Enum<?> value && value.name().equals("RACES");
    }

    public boolean canOpen(boolean preview, boolean canon, boolean awaiting) {
        return choosingRace && !preview && !canon && !awaiting;
    }

    public static int buttonX(int screenWidth) {
        return Math.max(0, screenWidth - MARGIN - ReincarnationRulesButtonSupport.SIZE);
    }

    public void openRules() {
        openingRules = true;
    }

    public void init() {
        if (openingRules) {
            openingRules = false;
            ignoredReleaseButton = 0;
        }
    }

    public void mousePressed() {
        ignoredReleaseButton = -1;
    }

    public void ignoreButtonRelease(int button) {
        ignoredReleaseButton = button;
    }

    public boolean consumeRelease(int button) {
        if (button < 0 || button != ignoredReleaseButton) return false;
        ignoredReleaseButton = -1;
        return true;
    }
}
