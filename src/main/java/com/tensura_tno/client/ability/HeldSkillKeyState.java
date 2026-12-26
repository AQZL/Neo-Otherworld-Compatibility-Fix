package com.tensura_tno.client.ability;

import java.util.HashMap;
import java.util.Map;

public final class HeldSkillKeyState<S> {
    public record Activation<S>(S skillId, int slot, int mode) {
    }

    private final Map<Integer, Activation<S>> held = new HashMap<>();
    private Object player;
    private Object level;
    private Object connection;

    public Activation<S> press(S skillId, int slot, int mode) {
        return held.put(slot, new Activation<>(skillId, slot, mode));
    }

    public Activation<S> release(int slot) {
        return held.remove(slot);
    }

    public void synchronize(Object player, Object level, Object connection) {
        if (player == null || level == null || connection == null) {
            reset();
            return;
        }
        if (this.player != player || this.level != level || this.connection != connection) {
            held.clear();
            this.player = player;
            this.level = level;
            this.connection = connection;
        }
    }

    public void reset() {
        held.clear();
        player = null;
        level = null;
        connection = null;
    }
}
