package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

public final class CentipedeAccessoryLayer extends InsectAccessoryLayer<CentipedeAccessoryLayer.Accessories> {
    private static final Parts PARTS = new Parts("centipede_player", InsectForm.CENTIPEDE_INSECTAR);
    private static final Map<Player, Accessories> PLAYERS = new IdentityHashMap<>();

    public CentipedeAccessoryLayer(PlayerRenderer parent) { super(parent, PARTS); }

    static void forget(Player player) { PLAYERS.remove(player); }
    public static boolean appliesTo(AbstractClientPlayer player) { return PARTS.appliesTo(player); }

    @Override Accessories forPlayer(AbstractClientPlayer player) {
        return appliesTo(player) ? PLAYERS.computeIfAbsent(player, Accessories::new) : null;
    }

    @Override void fitArm(PoseStack pose, Accessories accessory, boolean left) {
        var player = (AbstractClientPlayer) accessory.getPlayer();
        if (player.getSkin().model() == PlayerSkin.Model.SLIM) {
            pose.translate((left ? 0.25f : -0.25f) / 16f, 0, 0);
            pose.scale(0.75f, 1, 1);
        }
    }

    @Override void fitLeg(PoseStack pose, Accessories accessory) {
        Player player = accessory.getPlayer();
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ArmorItem) pose.scale(1, 1, 0.62f);
        else if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem) pose.scale(1, 1, 0.75f);
    }

    @Override boolean shouldRenderBone(Accessories accessory, String name) {
        Player player = accessory.getPlayer();
        return switch (name) {
            case "body" -> !player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
            case "cephalon" -> player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
            case "dorsum", "lumbar", "left_vambrace", "right_vambrace" ->
                    !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem);
            case "left_spurs", "right_spurs" -> {
                if (!blocking(player)) yield true;
                var arm = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                        ? player.getMainArm() : player.getMainArm().getOpposite();
                yield name.equals("left_spurs") != (arm == HumanoidArm.LEFT);
            }
            default -> true;
        };
    }

    private static boolean blocking(Player player) {
        return player.isUsingItem() && player.getUseItem().getUseAnimation() == UseAnim.BLOCK;
    }

    enum Motion {
        IDLE, WALK, RUN, SNEAK, SWIM, THREAT, JUMP, BITE(15.2), TAIL_SWEEP(23.2), TAIL_PINCH(19.2);

        final double swingTicks;
        final RawAnimation clip = RawAnimation.begin().thenPlay(key());

        Motion() { this(0); }
        Motion(double swingTicks) { this.swingTicks = swingTicks; }

        String key() { return "animation.centipede_player.accessory_" + name().toLowerCase(Locale.ROOT); }

        static Motion strike(boolean crouching, boolean sprinting) {
            if (crouching) return TAIL_PINCH;
            return sprinting ? TAIL_SWEEP : BITE;
        }

        static Motion ground(boolean crouching, boolean moving, boolean sprinting, boolean armed) {
            if (crouching) return SNEAK;
            if (!moving) return armed ? THREAT : IDLE;
            return sprinting ? RUN : WALK;
        }
    }

    static final class Accessories extends RacePlayerAnimatable {
        private Motion current = Motion.IDLE;
        private int lastSwing, jumpEnd;
        private boolean inAir;

        Accessories(Player player) { super(player); }

        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "accessories", 1, this::animate));
        }

        private static boolean weapon(ItemStack stack) {
            return stack.is(ItemTags.WEAPON_ENCHANTABLE) || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
                    || stack.is(ItemTags.TRIDENT_ENCHANTABLE) || stack.is(ItemTags.BOW_ENCHANTABLE)
                    || stack.is(ItemTags.CROSSBOW_ENCHANTABLE);
        }

        private Motion motion(AnimationController<Accessories> controller) {
            boolean air = airborne(player);
            boolean jumped = air && !inAir && player.getY() > player.yOld;
            inAir = air;
            if (player.isDeadOrDying() || player.isSleeping() || player.isPassenger()) return Motion.IDLE;
            if (blocking(player)) return Motion.THREAT;
            boolean crouching = player.isCrouching() || player.isVisuallyCrawling();
            if (player.swinging && !player.isUsingItem()) {
                boolean start = current.swingTicks == 0 || player.swingTime < lastSwing;
                lastSwing = player.swingTime;
                if (!start) return current;
                controller.forceAnimationReset();
                return Motion.strike(crouching, player.isSprinting());
            }
            if (player.isSwimming() || (player.isInWaterOrBubble() && !player.onGround())) return Motion.SWIM;
            if (jumped) {
                controller.forceAnimationReset();
                jumpEnd = player.tickCount + 19;
                return Motion.JUMP;
            }
            if (current == Motion.JUMP && player.tickCount < jumpEnd && (air || player.onGround())) return Motion.JUMP;
            if (air || player.isFallFlying() || player.getAbilities().flying) return Motion.IDLE;
            boolean moving = moving(player);
            return Motion.ground(crouching, moving, player.isSprinting(), !moving && !player.isUsingItem()
                    && (weapon(player.getMainHandItem()) || weapon(player.getOffhandItem())));
        }

        private PlayState animate(AnimationState<Accessories> state) {
            var controller = state.getController();
            current = motion(controller);
            double speed = switch (current) {
                case WALK, RUN -> Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld)
                        / (current == Motion.RUN ? 0.28 : 0.17), 0.5, 2.5);
                case BITE, TAIL_SWEEP, TAIL_PINCH -> Mth.clamp(current.swingTicks
                        / Math.max(1, player.getCurrentSwingDuration()), 0.5, 5);
                default -> 1;
            };
            controller.setAnimationSpeed(speed);
            return state.setAndContinue(current.clip);
        }
    }
}
