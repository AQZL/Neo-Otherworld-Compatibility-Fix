package com.tensura_tno.client.race;

import com.tensura_tno.race.SculkForm;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

final class SculkPlayer extends MouthItemPlayer {
    private static final Map<Player, SculkPlayer> PLAYERS = new IdentityHashMap<>();
    private static final Map<Player, SculkPlayer> PREVIEWS = new IdentityHashMap<>();

    enum Motion {
        IDLE, WALK, RUN, SWIM, FLY, JUMP, HURT, DEATH, DIG, EMERGE, LISTEN, SNIFF, ROAR,
        ATTACK, SNAP, SLAM, DRILL, CROSS_SLASH, REAP, LIGHTNING_DASH, LAVA_SURGE, VEIL,
        ECHO_PULSE, ECHO_GUARD, SHRIEK, SONIC_BOOM, ULTRASONIC_WAVE, SOUL_BURST, SOUL_HARVEST,
        HEAT_WAVE, FLAME_BREATH, HELL_HALL, DISCHARGE, OVERLOAD, LIGHTNING_DOMINATION, DIVINE_KI_RELEASE;

        String key(SculkForm form) { return "animation." + form.path + "." + name().toLowerCase(Locale.ROOT); }
    }

    private final SculkForm form;
    private final BakedAnimations animations;
    private final boolean preview;
    private final EnumMap<Motion, RawAnimation> clips = new EnumMap<>(Motion.class);
    private final InsectFlight flight = InsectFlight.glidingOnly();
    private Motion current = Motion.IDLE, spell;
    private int spellEnd, emergeEnd, lastSwing = -1, lastHurt, lastTick = -1;
    private InteractionHand strikeHand;
    private boolean buried, restart;
    private float partial, swingProgress, strikeWeight;

    void beginFrame(float partial) {
        this.partial = partial;

        boolean interrupted = striking() && player.swinging && player.swingTime == 0
                && player.attackAnim == 0 && player.oAttackAnim > 0;
        strikeWeight = interrupted ? 1 - partial : 1;
        float t = interrupted ? player.oAttackAnim : Mth.clamp(player.getAttackAnim(partial), 0, 1);

        swingProgress = t + .05f * Mth.sin(2 * Mth.PI * t);
    }

    boolean striking() { return strikeHand != null; }

    float strikeWeight() { return striking() ? strikeWeight : 1; }

    float weaponSwing() {
        return striking() && strikeHand == heldHand() ? strikeWeight * Mth.sin(swingProgress * Mth.PI) : 0;
    }

    boolean leftStrike() {
        return striking() && BipedRaceAnimatable.armFor(player.getMainArm(), strikeHand) == HumanoidArm.LEFT;
    }

    @Override InteractionHand heldHand() {
        if (striking() && !player.isUsingItem() && !player.getItemInHand(strikeHand).isEmpty()) return strikeHand;
        return super.heldHand();
    }

    private SculkPlayer(Player player, SculkForm form, BakedAnimations animations, boolean preview) {
        super(player);
        this.form = form;
        this.animations = animations;
        this.preview = preview;
        for (var motion : Motion.values()) {
            String key = motion.key(form);
            if (animations.getAnimation(key) == null) continue;

            clips.put(motion, switch (motion) {
                case LISTEN, SNIFF -> RawAnimation.begin().thenLoop(key);
                default -> RawAnimation.begin().thenPlay(key);
            });
        }
    }

    static SculkPlayer get(Player player, SculkForm form, BakedAnimations animations) {
        boolean preview = RaceModelPreview.current(player) != null;
        var cache = preview ? PREVIEWS : PLAYERS;
        var proxy = cache.get(player);
        if (proxy == null || proxy.form != form || proxy.animations != animations) {
            proxy = new SculkPlayer(player, form, animations, preview);
            cache.put(player, proxy);
        }
        return proxy;
    }

    static void forget(Player player) {
        PLAYERS.remove(player);
        PREVIEWS.remove(player);
    }

    @Override ItemStack itemForBone(String bone) {
        if (preview || player.isSleeping()) return ItemStack.EMPTY;
        if (!form.floating()) return super.itemForBone(bone);
        if (!bone.equals("left_grip") && !bone.equals("right_grip")) return ItemStack.EMPTY;
        var arm = BipedRaceAnimatable.armFor(player.getMainArm(), heldHand());
        return (arm == HumanoidArm.LEFT) == bone.equals("left_grip") ? heldItem() : ItemStack.EMPTY;
    }

    static Motion strike(SculkForm form, boolean special) {
        if (!special) return Motion.ATTACK;
        return switch (form) {
            case SCULK_WORM -> Motion.SNAP;
            case SOUL_SHRIEKER -> Motion.SOUL_BURST;
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR -> Motion.DRILL;
            case WARDEN, ENFLAMED_ABERRATION, VIOLENCE_DEITY -> Motion.SLAM;
            case MAGMA_WORM -> Motion.LAVA_SURGE;
            case LIGHTNING_ABERRATION, OVERLOADING_WORM -> Motion.LIGHTNING_DASH;
            case SOUL_ABERRATION, DISSONANCE_DEITY -> Motion.CROSS_SLASH;
            case REAPER_ABERRATION -> Motion.REAP;
        };
    }

    static Motion skill(SculkForm form, ResourceLocation skill) {
        return switch (skill.toString()) {
            case "tensura:sense_soundwave" -> form == SculkForm.SCULK_WORM ? Motion.ECHO_PULSE
                    : form == SculkForm.WARDEN ? Motion.SNIFF : Motion.LISTEN;
            case "tensura:ultrasonic_waves" -> switch (form) {
                case SOUL_SHRIEKER -> Motion.SHRIEK;
                case WARDEN -> Motion.SONIC_BOOM;
                case SOUL_ABERRATION -> Motion.ULTRASONIC_WAVE;
                case REAPER_ABERRATION -> Motion.SOUL_HARVEST;
                default -> null;
            };
            case "tensura:divine_ki_release" -> Motion.DIVINE_KI_RELEASE;
            case "tensura:flame_breath" -> form == SculkForm.MOLTEN_PERFORATOR ? Motion.HEAT_WAVE : Motion.FLAME_BREATH;
            case "tensura:heat_wave" -> Motion.HEAT_WAVE;
            case "mysticism:hell_hall" -> Motion.HELL_HALL;
            case "mysticism:discharge", "tensura:lightning_manipulation" ->
                    form == SculkForm.OVERLOADING_WORM ? Motion.OVERLOAD : Motion.DISCHARGE;
            case "tensura:lightning_domination", "mysticism:dissonance" -> Motion.LIGHTNING_DOMINATION;
            default -> null;
        };
    }

    void cast(ResourceLocation skill) {
        var motion = skill(form, skill);
        if (motion == null || !clips.containsKey(motion)) return;
        spell = motion;
        spellEnd = player.tickCount + (int) Math.ceil(length(motion));
        restart = true;
    }

    boolean digging() { return current == Motion.DIG || current == Motion.EMERGE; }

    private double length(Motion motion) { return animations.getAnimation(motion.key(form)).length(); }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "sculk", 0, this::animate) {
            @Override protected double adjustTick(double tick) {
                double elapsed = super.adjustTick(tick);
                if (getAnimationState() != State.RUNNING) return elapsed;
                if (striking()) return getCurrentAnimation().animation().length() * Math.min(swingProgress, .9999f);
                if (current == Motion.DEATH) return length(current) * Math.clamp((player.deathTime + partial) / 19, 0, .9999);

                if (current == Motion.ECHO_GUARD || current == Motion.VEIL) return Math.min(elapsed, length(current) * .54);
                return elapsed;
            }
        });
    }

    private Motion choose(boolean newSwing, InteractionHand hand) {
        strikeHand = null;
        if (preview) return Motion.IDLE;
        int tick = player.tickCount;
        boolean moving = moving(player);
        boolean crouch = player.isCrouching() || player.isVisuallyCrawling();
        boolean digging = clips.containsKey(Motion.DIG) && crouch && !moving && player.onGround()
                && player.getXRot() > 50 && !player.isInWaterOrBubble() && !player.isPassenger();
        if (player.isDeadOrDying() || player.isSleeping() || player.hurtTime > 0 || player.swinging
                || player.isUsingItem() || tick < spellEnd) {
            buried = false;
            emergeEnd = 0;
        }
        if (player.isDeadOrDying() || player.isSleeping() || player.hurtTime > 0) {
            spellEnd = 0;
            if (player.isDeadOrDying()) return Motion.DEATH;
            return player.isSleeping() ? Motion.IDLE : Motion.HURT;
        }
        if (tick < spellEnd) return spell;
        if (player.isUsingItem()) {
            switch (player.getUseItem().getUseAnimation()) {
                case BLOCK -> {
                    if (form == SculkForm.WARDEN) return Motion.ECHO_GUARD;
                    if (clips.containsKey(Motion.VEIL)) return Motion.VEIL;
                }
                case TOOT_HORN -> {
                    if (form == SculkForm.SOUL_ABERRATION) return Motion.SOUL_BURST;
                    if (clips.containsKey(Motion.ROAR)) return Motion.ROAR;
                }
                default -> { }
            }
        } else if (hand != null) {
            strikeHand = hand;
            return newSwing ? strike(form, crouch || player.isSprinting()) : current;
        }
        if (digging && !player.isUsingItem()) {
            buried = true;
            return Motion.DIG;
        }
        if (buried) {
            buried = false;
            emergeEnd = tick + (int) Math.ceil(length(Motion.EMERGE));
        }
        if (player.isPassenger()) return Motion.IDLE;
        if (player.isSwimming() || ((player.isInWaterOrBubble() || player.isInLava()) && !player.onGround())) return Motion.SWIM;
        if (player.onClimbable()) return Motion.WALK;
        if (flight.flying()) return clips.containsKey(Motion.FLY) ? Motion.FLY : Motion.SWIM;
        if (airborne(player)) return clips.containsKey(Motion.JUMP) && (current == Motion.JUMP || player.getY() > player.yOld)
                ? Motion.JUMP : Motion.IDLE;
        if (moving) emergeEnd = 0;
        if (tick < emergeEnd) return Motion.EMERGE;
        if (moving) return player.isSprinting() && !crouch ? Motion.RUN : Motion.WALK;
        if (crouch) return form == SculkForm.WARDEN ? Motion.SNIFF : Motion.LISTEN;
        return Motion.IDLE;
    }

    private PlayState animate(AnimationState<SculkPlayer> state) {
        boolean gap = player.tickCount - lastTick > 3;
        if (gap) {
            buried = false;
            emergeEnd = 0;
        }
        lastTick = player.tickCount;
        flight.update(player);

        boolean finishing = striking() && !gap && player.swingTime <= 0 && (player.oAttackAnim > 0
                || player.swingTime < 0 && player.attackAnim > 0);
        var hand = finishing ? strikeHand : player.swinging ? player.swingingArm : null;
        boolean newSwing = !finishing && (gap || !striking() || lastSwing < 0 || player.swingTime < lastSwing);
        Motion previous = current;
        boolean wasStriking = striking();
        current = choose(newSwing, hand);
        var controller = state.getController();

        if (current != previous || restart) controller.transitionLength(striking() != wasStriking ? 1 : 0);
        if (restart || (current == Motion.HURT && player.hurtTime > lastHurt)) {
            controller.forceAnimationReset();
        }
        restart = false;
        lastSwing = finishing ? -1 : player.swingTime;
        lastHurt = player.hurtTime;
        var clip = clips.get(current);
        if (clip == null) return PlayState.STOP;
        double speed = switch (current) {
            case WALK, RUN -> player.onClimbable() ? climbSpeed(state, clip)
                    : Mth.clamp(Math.hypot(player.getX() - player.xOld, player.getZ() - player.zOld)
                            / (current == Motion.RUN ? .28 : .17), .4, 2.5);
            case HURT -> length(current) / 10;
            case JUMP -> length(current) / 11;
            default -> 1;
        };
        controller.setAnimationSpeed(speed);
        return state.setAndContinue(clip);
    }
}
