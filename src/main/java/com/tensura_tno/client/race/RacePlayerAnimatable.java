package com.tensura_tno.client.race;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

abstract class RacePlayerAnimatable implements GeoAnimatable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected final Player player;

    RacePlayerAnimatable(Player player) {
        this.player = player;
    }

    public final Player getPlayer() { return player; }
    public final long getInstanceId() { return player.getId(); }
    @Override public final AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public final double getTick(Object ignored) { return player.tickCount; }
    @Override public double getBoneResetTime() { return 2; }

    static void syncClock(AnimationState<? extends RacePlayerAnimatable> state) {
        state.setData(DataTickets.TICK, (double) state.getAnimatable().getPlayer().tickCount + state.getPartialTick());
    }

    static boolean shouldSit(Player player) {
        var vehicle = player.getVehicle();
        return vehicle != null && vehicle.shouldRiderSit();
    }

    static boolean moving(Player p) {
        double dx = p.getX() - p.xOld;
        double dz = p.getZ() - p.zOld;
        return dx * dx + dz * dz > 1.0E-4;
    }

    static boolean airborne(Player p) {
        return !p.onGround() && !p.isPassenger() && !p.isInWaterOrBubble() && !p.isInLava()
                && !p.isSleeping() && !p.isVisuallySwimming() && !p.onClimbable()
                && !p.isFallFlying() && !p.isAutoSpinAttack() && !p.getAbilities().flying;
    }

    static float bodyYaw(Player p, float partial) {
        if (shouldSit(p) && p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity mount) {
            float yaw = Mth.rotLerp(partial, mount.yBodyRotO, mount.yBodyRot);
            float head = Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot);
            float delta = Mth.clamp(Mth.wrapDegrees(head - yaw), -85, 85);
            return head - delta * (Math.abs(delta) > 50 ? 0.8f : 1f);
        }
        return Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
    }

    static float headYaw(Player p, float partial) {
        return Mth.wrapDegrees(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot) - bodyYaw(p, partial));
    }
}
