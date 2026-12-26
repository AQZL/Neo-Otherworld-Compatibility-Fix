package com.tensura_tno.client.race;

import com.tensura_tno.race.DaemonForm;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class DaemonPlayer extends RacePlayerAnimatable {
    private static final Map<UUID, DaemonPlayer> PLAYERS = new HashMap<>();
    private final Map<String, RawAnimation> clips = new HashMap<>();
    private final DaemonForm form;
    private int lastTick = -1, levelTicks, takeoffEnd, landEnd, lastSwing = -1;
    private boolean airborne, powered;
    boolean right, left, aiming, aimLeft, drawingBow;

    static float shoulderYaw(boolean aimLeft, boolean leftShoulder, boolean bow) {
        float degrees = bow ? (aimLeft == leftShoulder ? 14 : 30) : 6;
        return (aimLeft ? degrees : -degrees) * Mth.DEG_TO_RAD;
    }

    private DaemonPlayer(Player player, DaemonForm form) {
        super(player);
        this.form = form;
    }

    static DaemonPlayer get(Player player, DaemonForm form) {
        DaemonPlayer current = PLAYERS.get(player.getUUID());
        if (current == null || current.player != player || current.form != form) {
            current = new DaemonPlayer(player, form);
            PLAYERS.put(player.getUUID(), current);
        }
        return current;
    }

    static void forget(Player player) {
        var current = PLAYERS.get(player.getUUID());
        if (current != null && current.player == player) PLAYERS.remove(player.getUUID());
    }

    static String key(DaemonForm form, String name) {
        return (form == DaemonForm.LESSER ? "animation.lesser_daemon_player." : "animation.arch_daemon_player.") + name;
    }

    private RawAnimation clip(String name) {
        return clips.computeIfAbsent(name, n -> RawAnimation.begin().thenPlay(key(form, n)));
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 2, this::move));
        if (form == DaemonForm.LESSER) controllers.add(new AnimationController<>(this, "arms", 1, this::act));
    }

    private PlayState move(AnimationState<DaemonPlayer> state) {
        int tick = player.tickCount;
        boolean moving = moving(player);
        double dy = player.getY() - player.yOld;
        boolean prone = player.isVisuallySwimming() || player.isAutoSpinAttack();
        boolean wet = player.isInWaterOrBubble();
        boolean air = !player.onGround() && !prone && !wet && !player.isInLava() && !player.isPassenger()
                && !player.isSleeping() && !player.onClimbable() && !player.isFallFlying();
        if (lastTick != tick) {
            boolean continuous = lastTick >= 0 && tick > lastTick && tick - lastTick <= 3;
            if (!continuous) {
                levelTicks = takeoffEnd = landEnd = 0;
                airborne = powered = false;
            }

            levelTicks = air && player != Minecraft.getInstance().player && Math.abs(dy) < 0.01 ? levelTicks + 1 : 0;
            boolean next = air && (player.getAbilities().flying || levelTicks >= 5);
            if (continuous && next && !powered) takeoffEnd = tick + 12;
            if (airborne && player.onGround()) landEnd = tick + 8;
            if (!player.onGround() || moving) landEnd = 0;
            powered = next;
            airborne = air || player.isFallFlying();
            lastTick = tick;
        }
        String name;
        if (player.isSleeping() || player.isDeadOrDying()) name = "idle";
        else if (shouldSit(player)) name = player.getVehicle() instanceof Boat || player.getVehicle() instanceof AbstractMinecart ? "sit" : "ride";
        else if (player.isFallFlying() || player.isAutoSpinAttack()) name = "glide";
        else if (prone) name = "swim";
        else if (player.onClimbable()) name = "climb";
        else if (wet && !player.onGround()) name = "idle_swim";
        else if (powered) name = tick < takeoffEnd ? "takeoff" : moving || Math.abs(dy) > 0.04 ? "fly" : "hover";
        else if (air) name = dy > 0 ? "jump" : "fall";
        else if (player.isCrouching()) name = moving ? "sneak_walk" : "sneak";
        else if (tick < landEnd) name = "land";
        else name = moving ? (player.isSprinting() ? "run" : "walk") : "idle";
        state.getController().setAnimationSpeed(name.equals("climb") && Math.abs(dy) < 0.001 ? 0 : 1);
        return state.setAndContinue(clip(name));
    }

    private static boolean charged(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
    }

    private PlayState act(AnimationState<DaemonPlayer> state) {
        var controller = state.getController();
        left = right = aiming = false;
        boolean attack = false;
        double speed = 1;
        String name = null;
        if (!player.isDeadOrDying() && !player.isSleeping()) {
            if (player.isUsingItem()) {
                boolean useLeft = BipedRaceAnimatable.armFor(player.getMainArm(), player.getUsedItemHand()) == HumanoidArm.LEFT;
                UseAnim use = player.getUseItem().getUseAnimation();
                name = switch (use) {
                    case EAT, DRINK -> "eat";
                    case BLOCK -> "shield";
                    case BOW -> "bow";
                    case CROSSBOW -> "crossbow";
                    case SPEAR -> "throw";
                    default -> "use";
                };
                drawingBow = use == UseAnim.BOW;
                aiming = drawingBow || use == UseAnim.CROSSBOW;
                aimLeft = useLeft;

                if (useLeft != (aiming || use == UseAnim.BLOCK)) name += "_mirror";
                left = aiming || useLeft;
                right = aiming || !useLeft;
            } else if (player.swinging) {
                boolean swingLeft = BipedRaceAnimatable.armFor(player.getMainArm(), player.swingingArm) == HumanoidArm.LEFT;
                Minecraft client = Minecraft.getInstance();
                attack = player != client.player || client.gameMode == null || !client.gameMode.isDestroying();
                name = (attack ? "attack" : "mine") + (swingLeft ? "_left" : "");
                left = attack || swingLeft;
                right = attack || !swingLeft;
                if (attack) {
                    if (lastSwing < 0 || player.swingTime < lastSwing) controller.forceAnimationReset();
                    speed = Mth.clamp(9.6 / Math.max(1, player.getCurrentSwingDuration() - 1), 0.5, 5);
                }
            } else if (charged(player.getMainHandItem()) || charged(player.getOffhandItem())) {
                boolean main = charged(player.getMainHandItem());
                drawingBow = false;
                aimLeft = (player.getMainArm() == HumanoidArm.LEFT) == main;
                name = aimLeft ? "crossbow" : "crossbow_mirror";
                left = right = aiming = true;
            } else if (player.hurtTime > 0) {
                name = "hurt";
                left = right = true;
            }
        }
        lastSwing = attack ? player.swingTime : -1;
        if (name == null) {
            state.resetCurrentAnimation();
            return PlayState.STOP;
        }
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(clip(name));
    }
}
