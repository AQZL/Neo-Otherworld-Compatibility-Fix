package com.tensura_tno.entity.spirit;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.tensura_tno.ai.SubordinateSkillAiController;
import com.tensura_tno.compat.BetterSubsFoxCompat;
import com.tensura_tno.race.fox_spirit.FoxSpiritSummonBonus;

import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FoxSpiritEntity extends Fox implements OwnableEntity, GeoEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_SUMMONER_UUID =
            SynchedEntityData.defineId(FoxSpiritEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public static final int CMD_FOLLOW = 0;
    public static final int CMD_WANDER = 1;
    public static final int CMD_STAY = 2;

    private static final EntityDataAccessor<Integer> DATA_OWNER_COMMAND =
            SynchedEntityData.defineId(FoxSpiritEntity.class, EntityDataSerializers.INT);

    private static final int ATTACK_SYNC_INTERVAL = 20;

    public static final String TAG_SUMMONER_UUID = "TnoSummonerUUID";

    public static final String TAG_COMMAND = "TnoCommand";

    public static final String TAG_WANDER_POS = "TnoWanderPos";

    private int attackSyncCounter;
    private @Nullable BlockPos wanderCenter;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private static final byte LEAP_EVENT = 80;
    private boolean launching;
    private int leapStart = -1;
    private int attackEnd, eatEnd, happyEnd, landEnd, shakeEnd, stationaryTicks, previousCommand;
    private boolean airborne, wasSwimming;

    private enum Motion {
        IDLE, WALK, RUN, JUMP, FALL, LAND, SIT, SLEEP, REST, LOOK_AT_OWNER, HAPPY,
        BEG, SNIFF, EAT, SHAKE, SWIM, ATTACK, HURT, BLINK;

        final RawAnimation clip = RawAnimation.begin().thenPlay("animation.white_fox." + name().toLowerCase(Locale.ROOT));
    }

    public FoxSpiritEntity(EntityType<? extends Fox> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();

        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.DANGER_OTHER, -1.0F);
        this.setPathfindingMalus(PathType.DAMAGE_OTHER, -1.0F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public double getTick(Object ignored) {
        return isAddedToLevel() ? tickCount : level().getGameTime();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 1, this::animate));
        controllers.add(new AnimationController<>(this, "eyes", 0, this::blink));
    }

    public void launchFromHead(Vec3 forward) {
        launching = true;
        setDeltaMovement(forward.scale(0.205).add(0, 0.31, 0));
    }

    public void announceLeap() {
        if (launching) level().broadcastEntityEvent(this, LEAP_EVENT);
    }

    public int leapAnimationAge() {
        return leapStart < 0 || tickCount >= leapStart + 19 ? -1 : tickCount - leapStart;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == LEAP_EVENT) {
            leapStart = tickCount;
            return;
        }
        super.handleEntityEvent(id);
        if (id == EntityEvent.FOX_EAT) eatEnd = tickCount + 14;
        if (id == EntityEvent.IN_LOVE_HEARTS) happyEnd = tickCount + 30;
    }

    private void updateClientMotion() {
        if (swinging && swingTime == -1) attackEnd = tickCount + 10;
        updateSwingTime();
        boolean swimming = isInWaterOrBubble();
        if (wasSwimming && !swimming) shakeEnd = tickCount + 18;
        wasSwimming = swimming;

        boolean landed = onGround() && Math.abs(getY() - lerpTargetY()) < 0.025;
        if ((airborne || leapStart >= 0) && landed && !swimming) landEnd = tickCount + 7;
        if (landed || swimming || leapAnimationAge() < 0) leapStart = -1;

        airborne = !landed && !swimming && !isPassenger() && Math.abs(getY() - yOld) > 0.002;
        if (previousCommand != getOwnerCommand()) {
            previousCommand = getOwnerCommand();
            stationaryTicks = 0;
        }
        double speed = Math.hypot(getX() - xOld, getZ() - zOld);
        if (speed > 0.01 || airborne || swimming || hurtTime > 0 || tickCount < attackEnd) {
            stationaryTicks = 0;
            if (airborne || swimming || speed > 0.10) landEnd = 0;
        } else {
            stationaryTicks++;
        }
    }

    private Motion motion(double speed) {
        if (isDeadOrDying()) return Motion.IDLE;
        int leap = leapAnimationAge();
        if (leap >= 0) return leap < 6 ? Motion.JUMP : Motion.FALL;
        if (hurtTime > 1) return Motion.HURT;
        if (tickCount < attackEnd) return Motion.ATTACK;
        if (isSleeping()) return Motion.SLEEP;
        if (isInWaterOrBubble()) return Motion.SWIM;
        if (airborne) return getY() > yOld ? Motion.JUMP : Motion.FALL;
        if (tickCount < landEnd) return Motion.LAND;
        if (tickCount < eatEnd) return Motion.EAT;
        if (speed > 0.01) return speed > 0.10 || isSprinting() ? Motion.RUN : Motion.WALK;
        if (tickCount < shakeEnd) return Motion.SHAKE;
        if (tickCount < happyEnd) return Motion.HAPPY;
        if (isSitting() || isPassenger()) return Motion.SIT;
        if (isFaceplanted()) return Motion.REST;
        if (isStayMode()) return stationaryTicks > 200 ? Motion.REST : Motion.SIT;
        if (isWanderMode() && stationaryTicks % 160 >= 125) return Motion.SNIFF;
        if (isFollowMode() && getSummoner() instanceof Player owner && distanceToSqr(owner) < 9) {
            if (isFood(owner.getMainHandItem()) || isFood(owner.getOffhandItem())) return Motion.BEG;
            if (owner.isSleeping()) return Motion.SLEEP;
            if (stationaryTicks < 46 && tickCount > 0) return Motion.LOOK_AT_OWNER;
        }
        return Motion.IDLE;
    }

    private PlayState animate(AnimationState<FoxSpiritEntity> state) {
        double speed = Math.hypot(getX() - xOld, getZ() - zOld);
        Motion motion = motion(speed);
        state.getController().setAnimationSpeed(switch (motion) {
            case WALK -> Mth.clamp(speed / 0.035, 0.65, 2.5);
            case RUN -> Mth.clamp(speed / 0.09, 1.0, 2.5);
            case JUMP -> leapAnimationAge() >= 0 ? 1.6 : 1.0;
            default -> 1.0;
        });
        return state.setAndContinue(motion.clip);
    }

    private PlayState blink(AnimationState<FoxSpiritEntity> state) {
        if (tickCount % 80 >= 72 && stationaryTicks == 0 && leapAnimationAge() < 0
                && !isSleeping() && !isDeadOrDying() && hurtTime == 0) {
            return state.setAndContinue(Motion.BLINK.clip);
        }
        state.resetCurrentAnimation();
        return PlayState.STOP;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Fox.createAttributes()
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SUMMONER_UUID, Optional.empty());
        builder.define(DATA_OWNER_COMMAND, CMD_FOLLOW);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.removeAllGoals(g -> true);
        this.targetSelector.removeAllGoals(g -> true);

        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SkillCastingGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(3, new FollowSummonerGoal(this, 1.0D, 6.0F, 2.5F));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new SummonerHurtTargetGoal(this));

        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    public Optional<UUID> getSummonerUUID() {
        return this.entityData.get(DATA_SUMMONER_UUID);
    }

    public void setSummonerUUID(@Nullable UUID uuid) {
        this.entityData.set(DATA_SUMMONER_UUID, Optional.ofNullable(uuid));
        IExistence existence = TensuraStorages.getExistenceFrom(this);
        existence.setSummoner(uuid);
        existence.markDirty();
    }

    @Override
    public @Nullable UUID getOwnerUUID() {
        return this.getSummonerUUID().orElse(null);
    }

    public @Nullable LivingEntity getSummoner() {
        return this.getSummonerUUID().map(uuid -> {
            if (this.level() instanceof ServerLevel sl) {
                Entity e = sl.getEntity(uuid);
                return e instanceof LivingEntity le ? le : null;
            }
            Player p = this.level().getPlayerByUUID(uuid);
            return p;
        }).orElse(null);
    }

    private boolean isAlliedWithSummoner(LivingEntity target) {
        UUID summonerId = this.getSummonerUUID().orElse(null);
        if (summonerId == null) return false;
        if (target.getUUID().equals(summonerId)) return true;
        IExistence existence = TensuraStorages.getExistenceFrom(target);
        return summonerId.equals(existence.getSummoner());
    }

    public int getOwnerCommand() {
        return this.entityData.get(DATA_OWNER_COMMAND);
    }

    public void setOwnerCommand(int command) {
        this.entityData.set(DATA_OWNER_COMMAND, command);
    }

    public boolean isFollowMode() { return getOwnerCommand() == CMD_FOLLOW; }

    public boolean isWanderMode() { return getOwnerCommand() == CMD_WANDER; }

    public boolean isStayMode()   { return getOwnerCommand() == CMD_STAY; }

    public @Nullable BlockPos getWanderCenter() { return this.wanderCenter; }

    public void setWanderCenter(@Nullable BlockPos pos) { this.wanderCenter = pos; }

    public void cycleCommandFor(Player player) {
        if (this.level().isClientSide()) return;
        int next = (getOwnerCommand() + 1) % 3;
        setOwnerCommand(next);
        SubordinateSkillAiController.cancel(this);
        if (next == CMD_WANDER) {
            this.wanderCenter = player.getOnPos().above();
            this.getNavigation().stop();
            this.setTarget(null);
        } else if (next == CMD_STAY) {
            this.getNavigation().stop();
            this.setTarget(null);
        } else {
        }

        MutableComponent message = switch (next) {
            case CMD_WANDER -> Component.translatable(
                    "tensura.message.pet.wander", this.getDisplayName());
            case CMD_STAY -> Component.translatable(
                    "tensura.message.pet.stay", this.getDisplayName());
            default -> Component.translatable(
                    "tensura.message.pet.follow", this.getDisplayName());
        };
        player.displayClientMessage(message.setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)), true);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        UUID summoner = getSummonerUUID().orElse(null);
        if (summoner != null && player.getUUID().equals(summoner)) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.level().isClientSide()
                    && player instanceof ServerPlayer serverPlayer
                    && player.isShiftKeyDown()
                    && stack.isEmpty()
                    && player.distanceTo(this) < 8.0F
                    && BetterSubsFoxCompat.tryOpenSubordinateMainMenu(serverPlayer, this.getId())) {
                return InteractionResult.sidedSuccess(player.level().isClientSide());
            }
            if (stack.isEmpty()) {
                cycleCommandFor(player);
                return InteractionResult.sidedSuccess(player.level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        UUID summonerId = this.getSummonerUUID().orElse(null);
        if (summonerId == null) return super.isAlliedTo(entity);
        if (entity.getUUID().equals(summonerId)) return true;
        if (entity instanceof LivingEntity le) {
            IExistence existence = TensuraStorages.getExistenceFrom(le);
            if (summonerId.equals(existence.getSummoner())) return true;
        }
        return super.isAlliedTo(entity);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        UUID summonerId = this.getSummonerUUID().orElse(null);
        if (summonerId != null) {
            if (causedBySummonerOrSubordinate(source.getEntity(), summonerId)) return false;
            if (causedBySummonerOrSubordinate(source.getDirectEntity(), summonerId)) return false;
        }
        return super.hurt(source, amount);
    }

    private static boolean causedBySummonerOrSubordinate(@Nullable Entity entity, UUID summonerId) {
        if (entity == null) return false;
        if (summonerId.equals(entity.getUUID())) return true;
        if (entity instanceof LivingEntity le) {
            UUID owner = SubordinateHelper.getSubordinateOwnerUUID(le);
            return summonerId.equals(owner);
        }
        return false;
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effectInstance) {
        if (effectInstance.getEffect().equals(TensuraMobEffects.MIND_CONTROL)) {
            return false;
        }
        return super.canBeAffected(effectInstance);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null) {
            UUID summonerId = this.getSummonerUUID().orElse(null);
            if (summonerId != null) {
                if (target.getUUID().equals(summonerId)) return;

                if (target instanceof LivingEntity) {
                    UUID targetOwner = SubordinateHelper.getSubordinateOwnerUUID(target);
                    if (summonerId.equals(targetOwner)) return;
                }

                if (target instanceof Player player && this.isAlliedTo(player)) return;
            }
        }
        super.setTarget(target);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected int getBaseExperienceReward() {
        return 0;
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
    }

    @Override
    protected boolean isImmobile() {
        return launching || super.isImmobile();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            updateClientMotion();
            return;
        }

        if (launching) {
            hasImpulse = true;
            launching = tickCount < 12 && !onGround() && !isInWaterOrBubble();
            if (launching) return;
        }
        if (++this.attackSyncCounter >= ATTACK_SYNC_INTERVAL) {
            this.attackSyncCounter = 0;
            this.syncAttackFromSummoner();
            this.syncMaxStatsFromSummoner();
        }

        UUID ownerId = this.getSummonerUUID().orElse(null);
        LivingEntity owner = this.getSummoner();
        LivingEntity target = SubordinateSkillAiController.resolveTarget(this);
        boolean combatAllowed = ownerId != null && owner != null && owner.isAlive()
                && owner.level() == this.level() && !this.isVehicle() && !this.isStayMode();
        SubordinateSkillAiController.tick(this, target, ownerId, combatAllowed);

        if (isStayMode() && this.getTarget() == null && !this.getNavigation().isDone()) {
            this.getNavigation().stop();
        }
    }

    private void syncAttackFromSummoner() {
        LivingEntity summoner = this.getSummoner();
        if (!(summoner instanceof Player player)) return;
        AttributeInstance ownAtk = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (ownAtk == null) return;

        float bonus = FoxSpiritSummonBonus.getBonusPercentage(player);
        double targetAtk = summoner.getAttributeValue(Attributes.ATTACK_DAMAGE) * (1.0 + bonus);

        if (Math.abs(ownAtk.getBaseValue() - targetAtk) > 0.001) {
            ownAtk.setBaseValue(targetAtk);
        }
    }

    private void syncMaxStatsFromSummoner() {
        LivingEntity summoner = this.getSummoner();
        if (!(summoner instanceof Player player)) return;

        float bonus = FoxSpiritSummonBonus.getBonusPercentage(player);

        AttributeInstance ownHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (ownHp != null) {
            double baseHp = summoner.getMaxHealth() * 0.5;

            double summonerBaseEP = (EnergyHelper.getBaseMaxAura(summoner) + EnergyHelper.getBaseMaxMagicule(summoner)) * 0.5;
            double foxCurrentEP = EnergyHelper.getBaseMaxAura(this) + EnergyHelper.getBaseMaxMagicule(this);
            double extraEP = Math.max(0, foxCurrentEP - summonerBaseEP);
            double epHealthBonus = extraEP / 1000.0;
            double targetMaxHp = (baseHp + epHealthBonus) * (1.0 + bonus);
            double oldBase = ownHp.getBaseValue();
            if (Math.abs(oldBase - targetMaxHp) > 0.001) {
                ownHp.setBaseValue(targetMaxHp);

                if (this.getHealth() >= oldBase - 0.5F) {
                    this.setHealth(this.getMaxHealth());
                }
            }
        }

        AttributeInstance ownShp = this.getAttribute(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        AttributeInstance playerShp = summoner.getAttribute(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        if (ownShp != null && playerShp != null) {
            double targetShp = playerShp.getValue() * 0.5 * (1.0 + bonus);
            double oldShpBase = ownShp.getBaseValue();
            if (Math.abs(oldShpBase - targetShp) > 0.001) {
                ownShp.setBaseValue(targetShp);
                IExistence foxEx = TensuraStorages.getExistenceFrom(this);
                if (foxEx.getSpiritualHealth() >= oldShpBase - 0.5) {
                    foxEx.setSpiritualHealth(targetShp);
                    foxEx.markDirty();
                }
            }
        }

        double targetMaxAura = EnergyHelper.getBaseMaxAura(summoner) * 0.5;
        double oldMaxAura = EnergyHelper.getBaseMaxAura(this);
        if (targetMaxAura > oldMaxAura + 0.001) {
            EnergyHelper.setMaxAura(this, targetMaxAura);
            IExistence foxEx = TensuraStorages.getExistenceFrom(this);
            if (foxEx.getAura() >= oldMaxAura - 0.5) {
                foxEx.setAura(targetMaxAura);
                foxEx.markDirty();
            }
        }

        double targetMaxMagic = EnergyHelper.getBaseMaxMagicule(summoner) * 0.5;
        double oldMaxMagic = EnergyHelper.getBaseMaxMagicule(this);
        if (targetMaxMagic > oldMaxMagic + 0.001) {
            EnergyHelper.setMaxMagicule(this, targetMaxMagic);
            IExistence foxEx = TensuraStorages.getExistenceFrom(this);
            if (foxEx.getMagicule() >= oldMaxMagic - 0.5) {
                foxEx.setMagicule(targetMaxMagic);
                foxEx.markDirty();
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.getSummonerUUID().ifPresent(uuid -> tag.putUUID(TAG_SUMMONER_UUID, uuid));
        tag.putInt(TAG_COMMAND, this.getOwnerCommand());
        if (this.wanderCenter != null) {
            tag.putLong(TAG_WANDER_POS, this.wanderCenter.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(TAG_SUMMONER_UUID)) {
            this.setSummonerUUID(tag.getUUID(TAG_SUMMONER_UUID));
        }
        if (tag.contains(TAG_COMMAND)) {
            int cmd = tag.getInt(TAG_COMMAND);
            this.setOwnerCommand(Math.max(CMD_FOLLOW, Math.min(CMD_STAY, cmd)));
        }
        if (tag.contains(TAG_WANDER_POS)) {
            this.wanderCenter = BlockPos.of(tag.getLong(TAG_WANDER_POS));
        }
    }

    @Override
    public @Nullable Fox getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return null;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal partner) {
        return false;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    private static class SkillCastingGoal extends Goal {
        private final FoxSpiritEntity fox;

        SkillCastingGoal(FoxSpiritEntity fox) {
            this.fox = fox;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return SubordinateSkillAiController.isCasting(this.fox);
        }

        @Override
        public boolean canContinueToUse() {
            return SubordinateSkillAiController.isCasting(this.fox);
        }

        @Override
        public void start() {
            this.fox.getNavigation().stop();
        }

        @Override
        public void tick() {
            this.fox.getNavigation().stop();
            LivingEntity target = SubordinateSkillAiController.getCastTarget(this.fox);
            if (target != null) {
                this.fox.getLookControl().setLookAt(target, 360.0F, 360.0F);
            }
        }
    }

    private static class FollowSummonerGoal extends Goal {
        private final FoxSpiritEntity fox;
        private final double speed;
        private final float startDistance;
        private final float stopDistance;
        private LivingEntity summoner;
        private int teleportCooldown;

        FollowSummonerGoal(FoxSpiritEntity fox, double speed, float startDistance, float stopDistance) {
            this.fox = fox;
            this.speed = speed;
            this.startDistance = startDistance;
            this.stopDistance = stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!this.fox.isFollowMode()) return false;
            LivingEntity s = this.fox.getSummoner();
            if (s == null || s.isSpectator()) return false;
            return this.fox.distanceTo(s) > this.startDistance;
        }

        @Override
        public boolean canContinueToUse() {
            if (!this.fox.isFollowMode()) return false;
            if (this.summoner == null) return false;
            if (this.fox.getNavigation().isDone()) return false;
            return this.fox.distanceTo(this.summoner) > this.stopDistance;
        }

        @Override
        public void start() {
            this.summoner = this.fox.getSummoner();
            this.teleportCooldown = 0;
        }

        @Override
        public void stop() {
            this.summoner = null;
            this.fox.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.summoner == null) return;
            this.fox.getLookControl().setLookAt(this.summoner, 10.0F, this.fox.getMaxHeadXRot());
            if (--this.teleportCooldown <= 0) {
                this.teleportCooldown = 10;
                if (this.fox.distanceTo(this.summoner) > 16.0F) {
                    teleportToSummoner();
                } else {
                    this.fox.getNavigation().moveTo(this.summoner, this.speed);
                }
            }
        }

        private void teleportToSummoner() {
            Vec3 pos = this.summoner.position();
            this.fox.moveTo(pos.x, pos.y, pos.z, this.fox.getYRot(), this.fox.getXRot());
            this.fox.getNavigation().stop();
        }
    }

    private static class SummonerHurtByTargetGoal extends Goal {
        private final FoxSpiritEntity fox;
        private LivingEntity attackerCandidate;
        private int timestamp;

        SummonerHurtByTargetGoal(FoxSpiritEntity fox) {
            this.fox = fox;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (this.fox.isStayMode()) return false;
            LivingEntity summoner = this.fox.getSummoner();
            if (summoner == null) return false;
            this.attackerCandidate = summoner.getLastHurtByMob();
            int newTs = summoner.getLastHurtByMobTimestamp();
            return this.attackerCandidate != null
                    && newTs != this.timestamp
                    && TargetingConditions.DEFAULT.test(this.fox, this.attackerCandidate)
                    && !this.fox.isAlliedTo(this.attackerCandidate);
        }

        @Override
        public void start() {
            this.fox.setTarget(this.attackerCandidate);
            LivingEntity s = this.fox.getSummoner();
            if (s != null) {
                this.timestamp = s.getLastHurtByMobTimestamp();
            }
            super.start();
        }
    }

    private static class SummonerHurtTargetGoal extends Goal {
        private final FoxSpiritEntity fox;
        private LivingEntity target;
        private int timestamp;

        SummonerHurtTargetGoal(FoxSpiritEntity fox) {
            this.fox = fox;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (this.fox.isStayMode()) return false;
            LivingEntity summoner = this.fox.getSummoner();
            if (summoner == null) return false;
            this.target = summoner.getLastHurtMob();
            int newTs = summoner.getLastHurtMobTimestamp();
            return this.target != null
                    && newTs != this.timestamp
                    && TargetingConditions.DEFAULT.test(this.fox, this.target)
                    && !this.fox.isAlliedTo(this.target);
        }

        @Override
        public void start() {
            this.fox.setTarget(this.target);
            LivingEntity s = this.fox.getSummoner();
            if (s != null) {
                this.timestamp = s.getLastHurtMobTimestamp();
            }
            super.start();
        }
    }

    public static void applyHalfStatsFrom(FoxSpiritEntity fox, LivingEntity summoner) {
        double playerMaxAura = EnergyHelper.getBaseMaxAura(summoner);
        double playerMaxMagic = EnergyHelper.getBaseMaxMagicule(summoner);
        EnergyHelper.setMaxAura(fox, playerMaxAura * 0.5);
        EnergyHelper.setMaxMagicule(fox, playerMaxMagic * 0.5);

        AttributeInstance shp = fox.getAttribute(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        if (shp != null) {
            shp.setBaseValue(summoner.getAttributeValue(TensuraAttributes.MAX_SPIRITUAL_HEALTH) * 0.5);
        }

        AttributeInstance hp = fox.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(summoner.getMaxHealth() * 0.5);
        }

        AttributeInstance atk = fox.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.setBaseValue(summoner.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }

        IExistence foxExistence = TensuraStorages.getExistenceFrom(fox);
        foxExistence.setAura(EnergyHelper.getBaseMaxAura(summoner) * 0.5);
        foxExistence.setMagicule(EnergyHelper.getBaseMaxMagicule(summoner) * 0.5);
        double maxShpVal = summoner.getAttributeValue(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        foxExistence.setSpiritualHealth(maxShpVal * 0.5);
        foxExistence.markDirty();

        fox.setHealth(fox.getMaxHealth());
    }
}
