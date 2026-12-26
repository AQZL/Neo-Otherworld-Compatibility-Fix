package com.tensura_tno.client.race;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.CrossbowItem;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Locale;

final class MerfolkTail implements GeoAnimatable {
    enum Motion {
        IDLE, WALK, RUN, SNEAK, SNEAK_WALK, JUMP, FALL, LAND, IDLE_SWIM, SWIM, SWIM_FAST,
        CLIMB, SIT, RIDE, ELYTRA, SLEEP, DEATH, ATTACK, ATTACK_LEFT, MINE, EAT, SHIELD, BOW,
        CROSSBOW, THROW, HURT;

        final RawAnimation animation = RawAnimation.begin().thenPlay("animation.merfolk_player." + name().toLowerCase(Locale.ROOT));
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Motion motion = Motion.IDLE;
    private int tick = -1;
    private int landingUntil;
    private boolean airborne;
    int overlay;
    boolean ghost;
    ResourceLocation texture = MerfolkTailTexture.BASE;

    void update(AbstractClientPlayer player, boolean riding, boolean crouching, float walkAmount) {
        boolean moving = walkAmount > 0.08f || player.getDeltaMovement().horizontalDistanceSqr() > 0.0004;
        boolean inAir = !player.onGround() && !player.isInWaterOrBubble() && !player.isInLava()
                && !player.onClimbable() && !player.isPassenger() && !player.isSleeping()
                && !player.isFallFlying() && !player.getAbilities().flying;
        if (tick != player.tickCount) {
            if (airborne && player.onGround() && player.tickCount - tick <= 2) landingUntil = player.tickCount + 8;
            airborne = inAir;
            tick = player.tickCount;
        }
        motion = select(player, riding, crouching, moving, inAir);
    }

    private Motion select(AbstractClientPlayer p, boolean riding, boolean crouching, boolean moving, boolean inAir) {
        if (p.isDeadOrDying()) return Motion.DEATH;
        if (p.isSleeping()) return Motion.SLEEP;
        if (riding) return p.getVehicle() instanceof Boat || p.getVehicle() instanceof AbstractMinecart
                ? Motion.SIT : Motion.RIDE;
        if (p.isFallFlying() || p.isAutoSpinAttack()) return Motion.ELYTRA;
        if (p.isVisuallySwimming()) return p.isInWater() && p.isSprinting() ? Motion.SWIM_FAST : Motion.SWIM;
        if (p.onClimbable()) return Motion.CLIMB;
        if (p.isInWaterOrBubble() && (!p.onGround() || p.isUnderWater())) return Motion.IDLE_SWIM;
        if (inAir) return p.getY() >= p.yOld ? Motion.JUMP : Motion.FALL;
        if (p.getAbilities().flying) return Motion.FALL;
        if (crouching) return moving ? Motion.SNEAK_WALK : Motion.SNEAK;
        if (moving) return p.isSprinting() ? Motion.RUN : Motion.WALK;
        if (tick < landingUntil) return Motion.LAND;

        if (p.hurtTime > 0) return Motion.HURT;
        if (p.isUsingItem()) {
            return switch (p.getUseItem().getUseAnimation()) {
                case EAT, DRINK -> Motion.EAT;
                case BOW -> Motion.BOW;
                case CROSSBOW -> Motion.CROSSBOW;
                case BLOCK -> Motion.SHIELD;
                case SPEAR -> Motion.THROW;
                default -> Motion.IDLE;
            };
        }
        if (p.swinging) {
            Minecraft client = Minecraft.getInstance();
            if (p == client.player && client.gameMode != null && client.gameMode.isDestroying()) return Motion.MINE;
            boolean left = (p.getMainArm() == HumanoidArm.LEFT) ^ (p.swingingArm == InteractionHand.OFF_HAND);
            return left ? Motion.ATTACK_LEFT : Motion.ATTACK;
        }
        if (p.getMainHandItem().getItem() instanceof CrossbowItem && CrossbowItem.isCharged(p.getMainHandItem())) {
            return Motion.CROSSBOW;
        }
        return Motion.IDLE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "tail", 3, state -> state.setAndContinue(motion.animation)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public double getTick(Object object) { return tick; }
    @Override public double getBoneResetTime() { return 3; }
}
