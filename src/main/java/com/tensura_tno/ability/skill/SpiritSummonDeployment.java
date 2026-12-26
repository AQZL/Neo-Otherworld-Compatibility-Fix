package com.tensura_tno.ability.skill;

import com.tensura_tno.ability.skill.SpiritSummonSkill.SpiritSummonPockets;
import com.tensura_tno.race.fox_spirit.FoxSpiritSummonBonus;
import com.tensura_tno.race.fox_spirit.SpiritSummonEntityHelper;
import io.github.manasmods.tensura.registry.data.TensuraCustomData;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class SpiritSummonDeployment {
    private SpiritSummonDeployment() {}

    public record Profile(String id, double bonusEP, double hp, double aura, double magicule,
                          int slots, double cost, boolean allowed) {}

    public static Profile profile(ServerPlayer owner, String entityId) {
        ResourceLocation id = ResourceLocation.tryParse(entityId);
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return unavailable(entityId);
        Entity probe = null;
        try {
            probe = BuiltInRegistries.ENTITY_TYPE.get(id).create(owner.level());
            return probe instanceof Mob mob ? profile(owner, mob, true) : unavailable(entityId);
        } catch (RuntimeException | LinkageError error) {
            return unavailable(entityId);
        } finally {
            if (probe != null) probe.discard();
        }
    }

    public static Profile profile(ServerPlayer owner, Mob mob, boolean preview) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        double bonus = Math.max(0, SpiritSummonPockets.getBonusEP(owner, id));
        var data = owner.level().registryAccess().registryOrThrow(TensuraCustomData.ENTITY_EXISTENCE)
                .get(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()));
        double aura = data == null ? EnergyHelper.getBaseMaxAura(mob) : data.minAura();
        double magicule = data == null ? EnergyHelper.getBaseMaxMagicule(mob) : data.minMagicule();
        double baseEp = aura + magicule;
        double hp = SpiritSummonHealth.previewMaxHealth(mob.getAttribute(Attributes.MAX_HEALTH),
                bonus, baseEp, preview ? FoxSpiritSummonBonus.getBonusPercentage(owner) : 0.0);
        if (!Double.isFinite(hp) || !Double.isFinite(bonus) || !Double.isFinite(aura) || !Double.isFinite(magicule)) {
            return unavailable(id);
        }
        int slots = SpiritSummonBalance.slots(hp);
        boolean allowed = slots > 0 && SpiritSummonLimits.isBossAllowed(mob)
                && SpiritSummonLimits.isMaxHealthAllowed(owner.level(), mob)
                && (!SpiritSummonLimits.isVanillaOnlyEnforced(owner.level())
                    || SpiritSummonLimits.isVanilla(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType())));
        return new Profile(id, bonus, hp, aura + bonus / 2, magicule + bonus / 2, slots,
                SpiritSummonBalance.summonCost(magicule, bonus), allowed);
    }

    private static Profile unavailable(String id) {
        return new Profile(id, 0, 0, 0, 0, 0, 0, false);
    }

    public static List<Mob> activeSummons(ServerPlayer owner, Mob except) {
        List<Mob> result = new ArrayList<>();
        for (ServerLevel level : owner.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && mob != except && mob.isAlive()
                        && SpiritSummonEntityHelper.isSpiritSummonOf(mob, owner)) result.add(mob);
            }
        }
        return result;
    }

    public static int usedCapacity(List<Mob> summons) {
        int used = 0;
        for (Mob mob : summons) {
            int slots = SpiritSummonBalance.slots(SpiritSummonLimits.normalMaxHealth(mob));

            slots = slots > 0 ? slots : 19;
            used += Math.max(slots, mob.getPersistentData().getInt("tensura_tno_reserved_summon_slots"));
        }
        return used;
    }

    public static boolean hasStrongDuplicate(Profile profile, List<Mob> summons) {
        return summons.stream().anyMatch(mob -> profile.id().equals(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())
                && (SpiritSummonBalance.isStrong(profile.slots())
                    || SpiritSummonBalance.isStrong(usedCapacity(List.of(mob)))));
    }

    public static boolean canDeploy(ServerPlayer owner, Profile profile, List<Mob> summons) {
        return profile.allowed() && summons.size() < FoxSpiritSummonBonus.getMaxSummons(owner)
                && usedCapacity(summons) + profile.slots() <= FoxSpiritSummonBonus.getCommandCapacity(owner)
                && !hasStrongDuplicate(profile, summons);
    }
}
