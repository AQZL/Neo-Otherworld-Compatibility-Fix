package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

final class InsectFlight {
    enum Phase { JUMP, FALL, TAKEOFF, HOVER, FLY, LAND, TOUCHDOWN }

    static InsectFlight bee() { return new InsectFlight(13, 13, 0); }
    static InsectFlight withWingFold() { return new InsectFlight(17, 9, 17); }
    static InsectFlight glidingOnly() { return new InsectFlight(0, 9, 0); }

    private final int takeoffTicks, landTicks, foldTicks;

    private int lastTick = -1, levelTicks, takeoffEnd, landEnd, foldEnd;
    private boolean airborne, flying;

    private InsectFlight(int takeoffTicks, int landTicks, int foldTicks) {
        this.takeoffTicks = takeoffTicks;
        this.landTicks = landTicks;
        this.foldTicks = foldTicks;
    }

    boolean flying() { return flying; }

    Phase update(Player p) {
        boolean powered = p.getAbilities().flying;
        boolean glide = p.isFallFlying() || p.isAutoSpinAttack();
        boolean free = !p.isPassenger() && !p.isSleeping() && !p.isDeadOrDying() && !p.onClimbable()
                && !p.isVisuallySwimming() && !p.isInWaterOrBubble() && !p.isInLava();
        boolean ground = p.onGround() && !powered && !glide;
        return select(p.tickCount, free && !ground, free && ground, glide, powered,
                p != Minecraft.getInstance().player, RacePlayerAnimatable.moving(p), p.getY() - p.yOld);
    }

    Phase select(int tick, boolean air, boolean ground, boolean glide, boolean powered,
                  boolean remote, boolean moving, double dy) {
        if (tick != lastTick) {
            boolean continuous = lastTick >= 0 && tick > lastTick && tick - lastTick <= 3;
            if (!continuous) {
                levelTicks = takeoffEnd = landEnd = foldEnd = 0;
                airborne = flying = false;
            }
            levelTicks = air && remote && !glide && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
            boolean next = air && (powered || glide || levelTicks >= 5);
            if (next && !flying && continuous) takeoffEnd = tick + takeoffTicks;
            if (!next || glide) takeoffEnd = 0;

            if (flying && !next) foldEnd = tick + foldTicks;
            if (next || (air && !airborne) || (!air && (!ground || moving))) foldEnd = 0;
            if (!ground || moving) landEnd = 0;
            else if (airborne && tick >= foldEnd) landEnd = tick + landTicks;
            airborne = air;
            flying = next;
            lastTick = tick;
        }
        if (tick < foldEnd) return Phase.TOUCHDOWN;
        if (!air) return ground && !moving && tick < landEnd ? Phase.LAND : null;
        if (!flying) return dy > 0 ? Phase.JUMP : Phase.FALL;
        if (tick < takeoffEnd) return Phase.TAKEOFF;
        return glide || moving || Math.abs(dy) > 0.04 ? Phase.FLY : Phase.HOVER;
    }
}
