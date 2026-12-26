package com.tensura_tno.client.compat;

public final class GreatSageAssessKeyGesture {
    public static final long HOLD_MILLIS = 250L;

    public enum Action { NONE, OPEN, CLOSE }

    private boolean pressed;
    private boolean openedOnPress;
    private boolean waitForRelease;
    private boolean scanning;
    private long pressedAt;

    public Action update(long now, boolean down, boolean startRequested, boolean usable,
                         boolean bindingAllowed, boolean active) {
        if (!usable) {
            cancelUntilRelease();
            return Action.NONE;
        }
        if (waitForRelease) {
            if (!down) waitForRelease = false;
            return Action.NONE;
        }
        if (!bindingAllowed) {
            if (pressed || down) cancelUntilRelease();
            return Action.NONE;
        }
        if (pressed) {
            if (!active) {
                cancelUntilRelease();
                if (!down) waitForRelease = false;
                return Action.NONE;
            }
            boolean longPress = now - pressedAt >= HOLD_MILLIS;
            if (down) {
                scanning = longPress;
                return Action.NONE;
            }
            pressed = false;
            scanning = false;

            return !openedOnPress && !longPress ? Action.CLOSE : Action.NONE;
        }
        if (!startRequested) {
            if (down) cancelUntilRelease();
            return Action.NONE;
        }

        pressedAt = now;
        openedOnPress = !active;
        pressed = down;
        scanning = false;

        if (!active) return Action.OPEN;
        return down ? Action.NONE : Action.CLOSE;
    }

    private void cancelUntilRelease() {
        pressed = false;
        scanning = false;
        waitForRelease = true;
    }

    public boolean scanning() {
        return scanning;
    }
}
