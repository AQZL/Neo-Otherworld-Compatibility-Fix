package com.tensura_tno.ability.skill;

import com.mojang.datafixers.util.Pair;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.compat.IceAndFireEntityCompat;
import com.tensura_tno.network.SpiritSummonPackets;
import com.tensura_tno.race.fox_spirit.FoxSpiritSummonBonus;
import com.tensura_tno.race.fox_spirit.SpiritSummonEntityHelper;
import com.tensura_tno.race.fox_spirit.SpiritSummonLifecycle;
import com.tensura_tno.registry.TensuraTNOSkills;
import dev.architectury.networking.NetworkManager;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.entity.human.CloneEntity;
import io.github.manasmods.tensura.entity.magic.MagicCircle;
import io.github.manasmods.tensura.entity.variant.MagicCircleVariant;
import io.github.manasmods.tensura.particle.TensuraParticleHelper;
import io.github.manasmods.tensura.registry.data.TensuraCustomData;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.entity.template.subclass.ILivingPartEntity;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class SpiritSummonSkill extends Skill {
    private static final double ABSORB_MP_COST = 500.0;

    private static final int ABSORB_COOLDOWN_SECONDS = 30;

    private static final int SUMMON_COOLDOWN_SECONDS = 5;
    private static final double ABSORB_RANGE = 5.0;

    private static final int CAST_TIME = 20;

    private static final int ANIMATION_TICKS = 40;

    private static final String NBT_ABSORB_TARGET = "SpiritAbsorbTargetUUID";
    private static final String NBT_CIRCLE_X      = "circleX";
    private static final String NBT_CIRCLE_Y      = "circleY";
    private static final String NBT_CIRCLE_Z      = "circleZ";
    private static final String NBT_SUMMON_UUID   = "SummonUUID";
    private static final String NBT_CIRCLE_ABSORB = "MagicCircleAbsorbID";
    private static final String NBT_CIRCLE_SUMMON = "MagicCircleSummonID";
    private static final String NBT_SUMMON_MP_COST = "SummonMagiculeCost";

    public static final String NBT_PENDING_SUMMON = "tensura_tno_pending_summon";

    public SpiritSummonSkill() {
        super(SkillType.INTRINSIC);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/skill/spirit_summon.png");
    }

    @Override
    public MutableComponent getColoredName() {
        MutableComponent name = super.getName();
        return name == null ? null : name.withColor(0x7B68EE);
    }

    @Override
    public int getModes(ManasSkillInstance instance) { return 2; }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case 0 -> "spirit_summon.absorb";
            case 1 -> "spirit_summon.summon";
            default -> "default";
        };
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return switch (mode) { case 0 -> 1; case 1 -> 0; default -> 0; };
    }

    @Override
    public double getMagiculeCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        if (mode == 0) return ABSORB_MP_COST;
        if (mode != 1) return 0.0;

        CompoundTag tag = instance.getTag();
        if (tag != null && tag.contains(NBT_SUMMON_MP_COST)) {
            return tag.getDouble(NBT_SUMMON_MP_COST);
        }
        if (entity instanceof ServerPlayer player) {
            String pendingId = player.getPersistentData().getString(NBT_PENDING_SUMMON);
            if (!pendingId.isEmpty()) {
                return getSummonMagiculeCost(player, pendingId);
            }
        }
        return 0.0;
    }

    @Override
    public boolean canIgnoreCoolDown(ManasSkillInstance instance, LivingEntity entity, int mode) {
        return false;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof ServerPlayer player)) return;
        switch (mode) {
            case 0 -> startAbsorb(instance, player);
            case 1 -> startSummon(instance, player);
        }
    }

    private void startAbsorb(ManasSkillInstance instance, ServerPlayer player) {
        if (instance.onCoolDown(0)) return;

        IExistence existence = TensuraStorages.getExistenceFrom(player);
        if (!player.isCreative() && existence.getMagicule() < ABSORB_MP_COST) {
            player.displayClientMessage(
                    Component.translatable("tensura.skill.lack_magicule")
                            .setStyle(Style.EMPTY.withColor(0xFF5555)), true);
            return;
        }

        Mob target = getTargetMobStrictly(player);
        if (SpiritSummonLifecycle.isSummoning(target)) return;
        if (target == null) return;

        if (!isCaptureAllowed(player, target, true)) return;

        CompoundTag tag = instance.getOrCreateTag();
        tag.putUUID(NBT_ABSORB_TARGET, target.getUUID());
        tag.putLong("AbsorbOwnerDamage", SpiritAbsorbInterruption.watch(player));
        tag.putLong("AbsorbTargetDamage", SpiritAbsorbInterruption.watch(target));
        tag.putDouble(NBT_CIRCLE_X, target.getX());
        tag.putDouble(NBT_CIRCLE_Y, target.getY());
        tag.putDouble(NBT_CIRCLE_Z, target.getZ());
        instance.markDirty();
    }

    private void startSummon(ManasSkillInstance instance, ServerPlayer player) {
        String pendingId = player.getPersistentData().getString(NBT_PENDING_SUMMON);
        if (!pendingId.isEmpty()) {
            if (instance.onCoolDown(1)) return;
            if (!SpiritSummonPockets.hasAbsorbedEntity(player, pendingId)) {
                player.getPersistentData().remove(NBT_PENDING_SUMMON);
                cleanupSummon(instance, player);
                return;
            }
            double summonCost = getSummonMagiculeCost(player, pendingId);
            IExistence existence = TensuraStorages.getExistenceFrom(player);
            if (!player.isCreative() && existence.getMagicule() < summonCost) {
                player.displayClientMessage(
                        Component.translatable("tensura.skill.lack_magicule")
                                .setStyle(Style.EMPTY.withColor(0xFF5555)), true);
                player.getPersistentData().remove(NBT_PENDING_SUMMON);
                cleanupSummon(instance, player);
                return;
            }

            if (!checkDeployment(player, SpiritSummonDeployment.profile(player, pendingId), null)) {
                cleanupSummonAndClearPending(instance, player);
                return;
            }

            BlockHitResult hitResult = ObjectSelectionHelper.getPlayerPOVHitResult(
                    player.level(), player, ClipContext.Fluid.NONE, 10.0);
            BlockPos hitPos = hitResult.getBlockPos();
            if (!player.level().getBlockState(hitPos.below()).isSolid()
                    || !player.level().getBlockState(hitPos.below(2)).isSolid()) {
                cleanupSummon(instance, player);
                return;
            }
            Vec3 pos = hitResult.getLocation();

            CompoundTag tag = instance.getOrCreateTag();
            tag.putDouble(NBT_CIRCLE_X, pos.x);
            tag.putDouble(NBT_CIRCLE_Y, pos.y);
            tag.putDouble(NBT_CIRCLE_Z, pos.z);
            tag.putDouble(NBT_SUMMON_MP_COST, summonCost);
            tag.remove(NBT_SUMMON_UUID);
            instance.markDirty();
        } else {
            var absorbedEntries = SpiritSummonPockets.getAbsorbedEntries(player);
            if (absorbedEntries.isEmpty()) {
                player.displayClientMessage(
                        Component.translatable("tensura_tno.spirit_summon.no_absorbed")
                                .setStyle(Style.EMPTY.withColor(0xFF5555)), true);
                return;
            }
            var active = SpiritSummonDeployment.activeSummons(player, null);
            JsonObject screen = new JsonObject();
            screen.addProperty("usedCapacity", SpiritSummonDeployment.usedCapacity(active));
            screen.addProperty("capacity", FoxSpiritSummonBonus.getCommandCapacity(player));
            screen.addProperty("activeCount", active.size());
            screen.addProperty("maxSummons", FoxSpiritSummonBonus.getMaxSummons(player));
            JsonArray entries = new JsonArray();
            for (var entry : absorbedEntries) {
                var profile = SpiritSummonDeployment.profile(player, entry.getString("id"));
                JsonObject item = new JsonObject();
                item.addProperty("id", profile.id());
                item.addProperty("bonusEP", profile.bonusEP());
                item.addProperty("hp", profile.hp());
                item.addProperty("aura", profile.aura());
                item.addProperty("magicule", profile.magicule());
                item.addProperty("slots", profile.slots());
                item.addProperty("cost", profile.cost());
                item.addProperty("available", SpiritSummonDeployment.canDeploy(player, profile, active));
                entries.add(item);
            }
            screen.add("entries", entries);
            NetworkManager.sendToPlayer(player, new SpiritSummonPackets.OpenScreenPayload(screen.toString()));
        }
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (entity.level().isClientSide()) return false;
        if (!(entity instanceof ServerPlayer player)) return false;
        return switch (mode) {
            case 0 -> handleAbsorbHeld(instance, player, heldTicks);
            case 1 -> handleSummonHeld(instance, player, heldTicks);
            default -> false;
        };
    }

    private boolean handleAbsorbHeld(ManasSkillInstance instance, ServerPlayer player, int heldTicks) {
        CompoundTag tag = instance.getOrCreateTag();
        if (!tag.hasUUID(NBT_ABSORB_TARGET)) return false;

        UUID targetUUID = tag.getUUID(NBT_ABSORB_TARGET);
        Entity targetEntity = ((ServerLevel) player.level()).getEntity(targetUUID);
        if (!(targetEntity instanceof Mob mob) || !mob.isAlive()) {
            cleanupAbsorb(instance);
            return false;
        }

        if (!player.isAlive() || player.isSpectator()
                || player.distanceToSqr(mob) > ABSORB_RANGE * ABSORB_RANGE
                || !player.hasLineOfSight(mob)
                || SpiritAbsorbInterruption.watch(player) != tag.getLong("AbsorbOwnerDamage")
                || SpiritAbsorbInterruption.watch(mob) != tag.getLong("AbsorbTargetDamage")) {
            reject(player, "absorb_interrupted");
            cancelAbsorb(instance, player);
            return false;
        }
        if (!isCaptureAllowed(player, mob, true)) {
            cancelAbsorb(instance, player);
            return false;
        }
        Pair<Double, Double> cost = Pair.of(0.0, ABSORB_MP_COST);
        int sinkTick = heldTicks - CAST_TIME;
        Vec3 mobPos = mob.position();
        MagicCircle.castMagicCircle(NBT_CIRCLE_ABSORB, 3.0F, 30, mobPos,
                MagicCircleVariant.DEMON, false, player, tag, instance, 0, cost);
        player.level().playSound(null, mobPos.x, mobPos.y, mobPos.z,
                (SoundEvent) TensuraSoundEvents.CAST_DARK.get(), SoundSource.PLAYERS, 0.5F, 1.2F);

        if (sinkTick < ANIMATION_TICKS) {
            return true;
        } else {
            completeAbsorb(instance, player, mob);
            return false;
        }
    }

    private void completeAbsorb(ManasSkillInstance instance, ServerPlayer player, Mob mob) {
        if (!isCaptureAllowed(player, mob, true)) {
            cancelAbsorb(instance, player);
            return;
        }
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        if (!player.isCreative() && existence.getMagicule() < ABSORB_MP_COST) {
            player.displayClientMessage(Component.translatable("tensura.skill.lack_magicule").withColor(0xFF5555), true);
            cancelAbsorb(instance, player);
            return;
        }
        if (!player.isCreative()) {
            existence.setMagicule(existence.getMagicule() - ABSORB_MP_COST);
            existence.markDirty();
        }

        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (entityId != null) {
            SpiritSummonPockets.addAbsorbedEntity(player, entityId.toString());
        }

        io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(player).getRace().ifPresent(raceInstance -> {
            int count = SpiritSummonPockets.getAbsorbedEntities(player).size();
            raceInstance.getOrCreateTag().putInt("absorbedTypesCount", count);
            raceInstance.markDirty();
        });

        mob.discard();

        instance.setCoolDown(ABSORB_COOLDOWN_SECONDS, 0);
        cleanupAbsorb(instance);
        instance.markDirty();
    }

    private static boolean isCaptureAllowed(ServerPlayer player, Mob target, boolean feedback) {
        if (!player.isAlive() || player.isSpectator() || !target.isAlive()
                || target.isInvulnerable() || SpiritSummonLifecycle.isSummoning(target)) return false;
        String error = null;
        Object[] args = {};
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        IExistence targetExistence = TensuraStorages.getExistenceFrom(target);
        if (IceAndFireEntityCompat.isDragonRemains(target)) error = "target_dragon_remains";
        else if (!SpiritSummonLimits.isBossAllowed(target)) error = "target_boss_blocked";
        else if (SpiritSummonLimits.isVanillaOnlyEnforced(player.level()) && !SpiritSummonLimits.isVanilla(id)) {
            error = "target_not_vanilla";
        } else if (!SpiritSummonLimits.isMaxHealthAllowed(player.level(), target)) {
            error = "target_max_hp_too_high";
            args = new Object[]{SpiritSummonLimits.getMaxHealthLimit(player.level())};
        } else if (targetExistence.getPermanentOwner() != null || targetExistence.getTemporaryOwner() != null
                || targetExistence.getSummoner() != null || SpiritSummonEntityHelper.isSpiritSummon(target)
                || (target instanceof net.minecraft.world.entity.OwnableEntity ownable && ownable.getOwnerUUID() != null)) {
            error = "target_has_owner";
        } else if (target.getHealth() > target.getMaxHealth() * 0.2F) {
            error = "target_hp_too_high";
        } else if (!SpiritSummonBalance.canCapture(target.getHealth(), target.getMaxHealth(),
                EnergyHelper.getBaseMaxEP(target), EnergyHelper.getBaseMaxEP(player),
                FoxSpiritSummonBonus.getEvolutionLevel(player))) {
            error = "target_ep_too_high";
            args = new Object[]{SpiritSummonBalance.captureEpRatio(FoxSpiritSummonBonus.getEvolutionLevel(player))};
        }
        if (error != null && feedback) reject(player, error, args);
        return error == null;
    }

    private static void reject(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("tensura_tno.spirit_summon." + key, args)
                .withColor(0xFF5555), true);
    }

    private static boolean checkDeployment(ServerPlayer player, SpiritSummonDeployment.Profile profile, Mob except) {
        if (!player.isAlive() || player.isSpectator()) return false;
        if (profile.slots() <= 0) {
            reject(player, "target_capacity_too_high");
            return false;
        }
        if (!profile.allowed()) {
            reject(player, "unavailable");
            return false;
        }
        var active = SpiritSummonDeployment.activeSummons(player, except);
        int limit = FoxSpiritSummonBonus.getMaxSummons(player);
        if (active.size() >= limit) {
            reject(player, "summon_limit_reached", limit);
            return false;
        }
        int used = SpiritSummonDeployment.usedCapacity(active);
        int capacity = FoxSpiritSummonBonus.getCommandCapacity(player);
        if (used + profile.slots() > capacity) {
            reject(player, "capacity_exceeded", profile.slots(), used, capacity);
            return false;
        }
        if (SpiritSummonDeployment.hasStrongDuplicate(profile, active)) {
            reject(player, "strong_type_limit");
            return false;
        }
        return true;
    }

    private void cleanupAbsorb(ManasSkillInstance instance) {
        CompoundTag tag = instance.getOrCreateTag();
        tag.remove(NBT_ABSORB_TARGET);
        tag.remove("AbsorbOwnerDamage");
        tag.remove("AbsorbTargetDamage");
        tag.remove(NBT_CIRCLE_X);
        tag.remove(NBT_CIRCLE_Y);
        tag.remove(NBT_CIRCLE_Z);
        tag.remove(NBT_CIRCLE_ABSORB);
        instance.markDirty();
    }

    private boolean handleSummonHeld(ManasSkillInstance instance, ServerPlayer player, int heldTicks) {
        CompoundTag tag = instance.getOrCreateTag();

        if (!tag.contains(NBT_CIRCLE_X)) return false;

        Vec3 circlePos = new Vec3(
                tag.getDouble(NBT_CIRCLE_X),
                tag.getDouble(NBT_CIRCLE_Y),
                tag.getDouble(NBT_CIRCLE_Z));

        BlockPos groundPos = ObjectSelectionHelper.getBlockPos(circlePos);
        if (!player.level().getBlockState(groundPos.below()).isSolid()
                || !player.level().getBlockState(groundPos.below(2)).isSolid()) {
            cancelSummon(instance, player);
            return false;
        }

        double summonCost = tag.contains(NBT_SUMMON_MP_COST)
                ? tag.getDouble(NBT_SUMMON_MP_COST)
                : getSummonMagiculeCost(player, player.getPersistentData().getString(NBT_PENDING_SUMMON));
        Pair<Double, Double> cost = Pair.of(0.0, summonCost);
        int riseTick = heldTicks - CAST_TIME;

        MagicCircle.castMagicCircle(NBT_CIRCLE_SUMMON, 3.0F, 30, circlePos,
                MagicCircleVariant.DEMON, false, player, tag, instance, 1, cost);
        player.level().playSound(null, circlePos.x, circlePos.y, circlePos.z,
                (SoundEvent) TensuraSoundEvents.CAST_DARK.get(), SoundSource.PLAYERS, 0.5F, 1.5F);

        if (riseTick < 0) {
            return true;
        } else {
            if (riseTick == 0) {
                createSummonEntity(instance, player, circlePos);
            }

            if (!tag.hasUUID(NBT_SUMMON_UUID)) {
                cleanupSummonAndClearPending(instance, player);
                return false;
            }
            UUID summonUUID = tag.getUUID(NBT_SUMMON_UUID);
            Entity summonEntity = ((ServerLevel) player.level()).getEntity(summonUUID);
            if (!(summonEntity instanceof Mob mob) || !mob.isAlive()) {
                cleanupSummonAndClearPending(instance, player);
                return false;
            }

            if (riseTick < ANIMATION_TICKS) {
                SpiritSummonLifecycle.refresh(mob);

                mob.setPos(mob.position().add(0, mob.getBbHeight() * 1.5F / 39.0, 0));
                TensuraParticleHelper.addServerParticlesAroundSelf(mob, ParticleTypes.PORTAL, 2.0);
                return true;
            } else {
                completeSummon(instance, player, mob);
                return false;
            }
        }
    }

    private void createSummonEntity(ManasSkillInstance instance, ServerPlayer player, Vec3 pos) {
        String pendingId = player.getPersistentData().getString(NBT_PENDING_SUMMON);
        if (pendingId.isEmpty() || !SpiritSummonPockets.hasAbsorbedEntity(player, pendingId)
                || !checkDeployment(player, SpiritSummonDeployment.profile(player, pendingId), null)) {
            cleanupSummonAndClearPending(instance, player);
            return;
        }

        ResourceLocation rl = ResourceLocation.tryParse(pendingId);
        if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
            cleanupSummonAndClearPending(instance, player);
            return;
        }

        EntityType<?> rawType = BuiltInRegistries.ENTITY_TYPE.get(rl);
        Entity created = rawType.create(player.level());
        if (!(created instanceof Mob mob)) {
            cleanupSummonAndClearPending(instance, player);
            return;
        }

        mob.setNoAi(true);
        mob.noPhysics = true;

        mob.setPos(pos.add(0, -1.5F * mob.getBbHeight(), 0));
        mob.finalizeSpawn((ServerLevelAccessor) player.level(),
                player.level().getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null);
        if (mob instanceof CloneEntity clone && clone.getSkill() == null) {
            clone.setSkill(instance);
        }
        SpiritSummonLifecycle.begin(mob, player);
        mob.getPersistentData().putInt("tensura_tno_reserved_summon_slots",
                SpiritSummonDeployment.profile(player, mob, true).slots());
        if (!player.level().addFreshEntity(mob)) {
            mob.discard();
            cleanupSummonAndClearPending(instance, player);
            return;
        }

        instance.getOrCreateTag().putUUID(NBT_SUMMON_UUID, mob.getUUID());
        instance.markDirty();
    }

    private void completeSummon(ManasSkillInstance instance, ServerPlayer player, Mob mob) {
        CompoundTag tag = instance.getOrCreateTag();
        String selectedId = player.getPersistentData().getString(NBT_PENDING_SUMMON);
        var profile = SpiritSummonDeployment.profile(player, mob, false);
        if (!selectedId.equals(profile.id()) || !SpiritSummonPockets.hasAbsorbedEntity(player, selectedId)
                || !checkDeployment(player, profile, mob)) {
            mob.discard();
            cleanupSummonAndClearPending(instance, player);
            return;
        }
        double summonCost = profile.cost();
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        if (!player.isCreative() && existence.getMagicule() < summonCost) {
            player.displayClientMessage(
                    Component.translatable("tensura.skill.lack_magicule")
                            .setStyle(Style.EMPTY.withColor(0xFF5555)), true);
            mob.discard();
            cleanupSummonAndClearPending(instance, player);
            return;
        }
        if (!player.isCreative()) {
            existence.setMagicule(existence.getMagicule() - summonCost);
            existence.markDirty();
        }

        if (mob instanceof io.github.manasmods.tensura.entity.template.subclass.ISubordinate sub) {
            sub.tame(player);
        } else if (mob instanceof net.minecraft.world.entity.TamableAnimal ta) {
            ta.setOwnerUUID(player.getUUID());
            ta.setTame(true, true);
        } else if (mob instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse) {
            horse.tameWithName(player);
        }
        if (mob instanceof io.github.manasmods.tensura.entity.template.TensuraRideableEntity rideable) {
            rideable.setSaddled(true);
        }
        mob.skipDropExperience();

        mob.addTag("stextras_had_owner");

        IExistence summonEx = TensuraStorages.getExistenceFrom(mob);
        SpiritSummonEntityHelper.markSpiritSummon(mob, player);
        summonEx.setSummonedSecond(FoxSpiritSummonBonus.getSummonDurationSeconds(player));

        ResourceLocation mobId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (mobId != null) {
            var registry = player.level().registryAccess().registryOrThrow(
                    TensuraCustomData.ENTITY_EXISTENCE);
            var data = registry.get(mobId);
            if (data != null) {
                int fixedAura = data.minAura();
                int fixedMagicule = data.minMagicule();

                AttributeInstance auraAttr = mob.getAttribute(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_AURA);
                if (auraAttr != null) {
                    auraAttr.setBaseValue(fixedAura);
                    summonEx.setAura(fixedAura);
                }
                AttributeInstance mpAttr = mob.getAttribute(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_MAGICULE);
                if (mpAttr != null) {
                    mpAttr.setBaseValue(fixedMagicule);
                    summonEx.setMagicule(fixedMagicule);
                }
            }

            double bonusEP = SpiritSummonPockets.getBonusEP(player, mobId.toString());
            if (bonusEP > 0.0) {
                double baseEP = EnergyHelper.getBaseMaxEP(mob);
                double bonusHalf = bonusEP / 2.0;
                EnergyHelper.gainAura(mob, bonusHalf, EnergyHelper.GainType.MAX);
                EnergyHelper.gainMagicule(mob, bonusHalf, EnergyHelper.GainType.MAX);

                if (baseEP > 0.0) {
                    AttributeInstance hpAttr = mob.getAttribute(
                            net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    if (hpAttr != null) {
                        SpiritSummonHealth.applyTraining(hpAttr, bonusEP, baseEP);
                        mob.setHealth(mob.getMaxHealth());
                    }
                }
            }
        }

        summonEx.markDirty();
        SpiritSummonLifecycle.finish(mob);
        mob.getPersistentData().remove("tensura_tno_reserved_summon_slots");

        String pendingId = player.getPersistentData().getString(NBT_PENDING_SUMMON);
        if (!pendingId.isEmpty()) {
            player.getPersistentData().remove(NBT_PENDING_SUMMON);
        }

        player.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                (SoundEvent) TensuraSoundEvents.CAST_DARK.get(), SoundSource.PLAYERS, 1.0F, 1.5F);
        TensuraParticleHelper.addServerParticlesAroundSelf(mob, ParticleTypes.FLASH, 3.0);
        TensuraParticleHelper.addServerParticlesAroundSelf(mob, ParticleTypes.FLASH, 2.0);

        instance.setCoolDown(SUMMON_COOLDOWN_SECONDS, 1);
        cleanupSummon(instance, player);
        instance.markDirty();
    }

    private void cleanupSummon(ManasSkillInstance instance, ServerPlayer player) {
        CompoundTag tag = instance.getOrCreateTag();
        tag.remove(NBT_SUMMON_UUID);
        tag.remove(NBT_CIRCLE_X);
        tag.remove(NBT_CIRCLE_Y);
        tag.remove(NBT_CIRCLE_Z);
        tag.remove(NBT_CIRCLE_SUMMON);
        tag.remove(NBT_SUMMON_MP_COST);
        instance.markDirty();
    }

    private void cleanupSummonAndClearPending(ManasSkillInstance instance, ServerPlayer player) {
        player.getPersistentData().remove(NBT_PENDING_SUMMON);
        cleanupSummon(instance, player);
    }

    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity,
                          int heldTicks, int keyNumber, int mode) {
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof ServerPlayer player)) return;
        switch (mode) {
            case 0 -> cancelAbsorb(instance, player);
            case 1 -> cancelSummon(instance, player);
        }
    }

    private void cancelAbsorb(ManasSkillInstance instance, ServerPlayer player) {
        cleanupAbsorb(instance);
    }

    private void cancelSummon(ManasSkillInstance instance, ServerPlayer player) {
        CompoundTag tag = instance.getTag();
        if (tag == null) { cleanupSummon(instance, player); return; }

        if (tag.hasUUID(NBT_SUMMON_UUID)) {
            UUID summonUUID = tag.getUUID(NBT_SUMMON_UUID);
            Entity summonEntity = ((ServerLevel) player.level()).getEntity(summonUUID);
            if (summonEntity instanceof Mob mob && SpiritSummonLifecycle.isSummoning(mob)) {
                mob.discard();
            }
        }

        cleanupSummon(instance, player);
    }

    private @Nullable Mob getTargetMobStrictly(ServerPlayer player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = player.level().clip(new ClipContext(eyePos, eyePos.add(lookVec.scale(ABSORB_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        AABB searchBox = player.getBoundingBox()
                .expandTowards(lookVec.scale(ABSORB_RANGE)).inflate(1.0);

        double closestDist = Double.MAX_VALUE;
        Mob hitMob = null;
        for (Entity entity : player.level().getEntities(player, searchBox)) {
            if (!(entity instanceof Mob mob)) continue;
            AABB entityBox = entity.getBoundingBox().inflate(0.3);
            Optional<Vec3> hit = entityBox.clip(eyePos, endPos);
            if (hit.isPresent()) {
                double dist = eyePos.distanceTo(hit.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    hitMob = mob;
                }
            }
        }

        if (hitMob instanceof ILivingPartEntity part) {
            Entity head = part.getHead();
            if (head instanceof Mob headMob) {
                hitMob = headMob;
            }
        }
        return hitMob;
    }

    public static void summonFromPocket(ServerPlayer player, String entityId) {
        if (!player.isAlive() || player.isSpectator()
                || !SpiritSummonPockets.hasAbsorbedEntity(player, entityId)) return;
        player.getPersistentData().putString(NBT_PENDING_SUMMON, entityId);
    }

    private static double getSummonMagiculeCost(ServerPlayer player, String entityId) {
        return SpiritSummonDeployment.profile(player, entityId).cost();
    }

    public static void removeAllActiveSummons(ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        List<Mob> toRemove = new java.util.ArrayList<>();
        for (Entity entity : ((ServerLevel) player.level()).getAllEntities()) {
            if (!(entity instanceof Mob mob)) continue;
            try {
                IExistence ex = TensuraStorages.getExistenceFrom(mob);
                if (playerUUID.equals(ex.getSummoner())
                        && ex.getSummonedAbility() != null
                        && ex.getSummonedAbility().getSkill() == TensuraTNOSkills.SPIRIT_SUMMON.get()) {
                    toRemove.add(mob);
                }
            } catch (Exception ignored) {}
        }
        for (Mob mob : toRemove) {
            mob.discard();
        }
    }

    public static class SpiritSummonPockets {
        private static final String TAG_ROOT     = "tensura_tno_spirit_summon";
        private static final String TAG_ABSORBED = "absorbed_entities";
        private static final String TAG_ENTITY_ID = "id";
        private static final String TAG_BONUS_EP  = "bonus_ep";

        public static java.util.List<String> getAbsorbedEntities(ServerPlayer player) {
            CompoundTag root = ensureMigrated(player);
            var list = new java.util.ArrayList<String>();
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct) {
                    list.add(ct.getString(TAG_ENTITY_ID));
                }
            }
            return list;
        }

        public static java.util.List<CompoundTag> getAbsorbedEntries(ServerPlayer player) {
            CompoundTag root = ensureMigrated(player);
            var list = new java.util.ArrayList<CompoundTag>();
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct) {
                    list.add(ct);
                }
            }
            return list;
        }

        public static double getBonusEP(ServerPlayer player, String entityId) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    return ct.getDouble(TAG_BONUS_EP);
                }
            }
            return 0.0;
        }

        public static boolean hasAbsorbedEntity(ServerPlayer player, String entityId) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    return true;
                }
            }
            return false;
        }

        public static void addAbsorbedEntity(ServerPlayer player, String entityId) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    return;
                }
            }
            CompoundTag entry = new CompoundTag();
            entry.putString(TAG_ENTITY_ID, entityId);
            entry.putDouble(TAG_BONUS_EP, 0.0);
            tagList.add(entry);
            root.put(TAG_ABSORBED, tagList);
            player.getPersistentData().put(TAG_ROOT, root);
        }

        public static void addBonusEP(ServerPlayer player, String entityId, double amount) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    ct.putDouble(TAG_BONUS_EP, ct.getDouble(TAG_BONUS_EP) + amount);
                    root.put(TAG_ABSORBED, tagList);
                    player.getPersistentData().put(TAG_ROOT, root);
                    return;
                }
            }
        }

        public static void setBonusEP(ServerPlayer player, String entityId, double value) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    ct.putDouble(TAG_BONUS_EP, value);
                    root.put(TAG_ABSORBED, tagList);
                    player.getPersistentData().put(TAG_ROOT, root);
                    return;
                }
            }
        }

        public static void removeAbsorbedEntity(ServerPlayer player, String entityId) {
            CompoundTag root = ensureMigrated(player);
            var tagList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            var newList = new net.minecraft.nbt.ListTag();
            for (var t : tagList) {
                if (t instanceof CompoundTag ct && !ct.getString(TAG_ENTITY_ID).equals(entityId)) {
                    newList.add(ct);
                }
            }
            root.put(TAG_ABSORBED, newList);
            player.getPersistentData().put(TAG_ROOT, root);
        }

        public static void clearAll(ServerPlayer player) {
            player.getPersistentData().remove(TAG_ROOT);
        }

        private static CompoundTag ensureMigrated(ServerPlayer player) {
            CompoundTag root = player.getPersistentData().getCompound(TAG_ROOT);
            if (!root.contains(TAG_ABSORBED)) return root;

            var compoundList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_COMPOUND);
            if (!compoundList.isEmpty()) return root;

            var stringList = root.getList(TAG_ABSORBED, net.minecraft.nbt.Tag.TAG_STRING);
            if (stringList.isEmpty()) return root;

            var newList = new net.minecraft.nbt.ListTag();
            for (var t : stringList) {
                CompoundTag entry = new CompoundTag();
                entry.putString(TAG_ENTITY_ID, t.getAsString());
                entry.putDouble(TAG_BONUS_EP, 0.0);
                newList.add(entry);
            }
            root.put(TAG_ABSORBED, newList);
            player.getPersistentData().put(TAG_ROOT, root);
            return root;
        }
    }
}
