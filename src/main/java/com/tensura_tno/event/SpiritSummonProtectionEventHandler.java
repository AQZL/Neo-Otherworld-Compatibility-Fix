package com.tensura_tno.event;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.fox_spirit.SpiritSummonEntityHelper;
import com.tensura_tno.race.fox_spirit.SpiritSummonLifecycle;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class SpiritSummonProtectionEventHandler {
    private SpiritSummonProtectionEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (!SpiritSummonEntityHelper.isSpiritSummon(mob)) return;
        if (mob.isDeadOrDying()) {
            mob.discard();
            event.setCanceled(true);
        } else if (SpiritSummonLifecycle.isSummoning(mob)) {
            if (SpiritSummonLifecycle.isAbandoned(mob)) mob.discard();

            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (SpiritSummonLifecycle.isSummoning(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (SpiritSummonLifecycle.isSummoning(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!SpiritSummonLifecycle.isSummoning(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!SpiritSummonLifecycle.isSummoning(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }
}
