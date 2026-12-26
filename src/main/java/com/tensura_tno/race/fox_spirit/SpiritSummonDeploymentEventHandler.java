package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.SpiritSummonBalance;
import com.tensura_tno.ability.skill.SpiritSummonDeployment;
import com.tensura_tno.ability.skill.SpiritSummonLimits;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class SpiritSummonDeploymentEventHandler {
    private static final Set<UUID> OWNERS_WITH_SUMMONS = new HashSet<>();

    private SpiritSummonDeploymentEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSummonJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) return;
        if (!SpiritSummonEntityHelper.isSpiritSummon(mob)) return;
        if (!isAllowedLiveSummon(mob)) {
            mob.discard();
            event.setCanceled(true);
            return;
        }
        UUID ownerId = SpiritSummonEntityHelper.getSpiritSummonOwnerUUID(mob);
        if (ownerId != null) OWNERS_WITH_SUMMONS.add(ownerId);
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null) return;

        List<Mob> summons = SpiritSummonDeployment.activeSummons(owner, mob);

        summons.add(mob);
        enforceBudget(owner, summons, mob);
        if (mob.isRemoved()) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer owner) {
            if (FoxSpiritSummonBonus.isFoxSpiritRace(owner)) {
                RaceAPI.getRaceFrom(owner).getRace().ifPresent(instance ->
                        SummonMaxEPRequirement.restoreFromPockets(instance, owner));
            }
            recheckOwner(owner);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer owner && owner.tickCount % 20 == 0
                && OWNERS_WITH_SUMMONS.contains(owner.getUUID())) {
            recheckOwner(owner);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OWNERS_WITH_SUMMONS.clear();
    }

    public static void recheckOwner(ServerPlayer owner) {
        enforceBudget(owner, SpiritSummonDeployment.activeSummons(owner, null), null);
    }

    private static void enforceBudget(ServerPlayer owner, List<Mob> summons, Mob joining) {
        summons.sort(Comparator.<Mob, Boolean>comparing(mob -> mob == joining).thenComparing(Mob::getUUID));
        SpiritSummonDeploymentBudget budget = new SpiritSummonDeploymentBudget(
                FoxSpiritSummonBonus.getEvolutionLevel(owner));
        boolean anyKept = false;
        for (Mob mob : summons) {
            int slots = SpiritSummonDeployment.usedCapacity(List.of(mob));
            String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            if (budget.admit(entityId, slots, isAllowedLiveSummon(mob))) {
                anyKept = true;
            } else {
                mob.discard();
            }
        }
        if (anyKept) OWNERS_WITH_SUMMONS.add(owner.getUUID());
        else OWNERS_WITH_SUMMONS.remove(owner.getUUID());
    }

    private static boolean isAllowedLiveSummon(Mob mob) {
        if (!SpiritSummonLimits.isBossAllowed(mob)) return false;

        return SpiritSummonLifecycle.isSummoning(mob)
                || SpiritSummonBalance.slots(SpiritSummonLimits.normalMaxHealth(mob)) > 0;
    }
}
