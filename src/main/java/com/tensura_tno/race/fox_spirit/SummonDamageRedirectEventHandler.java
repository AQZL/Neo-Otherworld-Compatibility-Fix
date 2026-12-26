package com.tensura_tno.race.fox_spirit;

import java.util.List;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.network.ContractLittleFoxPackets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public class SummonDamageRedirectEventHandler {
    private static final double REDIRECT_RANGE = 16.0;
    private static final double REDIRECT_RANGE_SQUARED = REDIRECT_RANGE * REDIRECT_RANGE;

    private static final ThreadLocal<RedirectContext> REDIRECTING = new ThreadLocal<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRedirectRebound(LivingIncomingDamageEvent event) {
        RedirectContext context = REDIRECTING.get();
        if (context != null && event.getEntity() == context.owner() && event.getSource() == context.source()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerHurt(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (REDIRECTING.get() != null) return;

        float fraction = SpiritSummonCombatBalance.redirectFraction(FoxSpiritSummonBonus.getEvolutionLevel(player));
        if (fraction <= 0.0F) return;
        float damage = event.getContainer().getNewDamage();
        if (!Float.isFinite(damage) || damage <= 0.0F) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        LivingEntity target;
        List<Mob> tempSummons = findActiveTempSummons(player);
        if (!tempSummons.isEmpty()) {
            target = tempSummons.get(player.getRandom().nextInt(tempSummons.size()));
        } else {
            FoxSpiritEntity fox = ContractLittleFoxPackets.findActiveFox(player);
            if (fox == null || !canReceiveRedirect(fox, player)) return;
            target = fox;
        }

        float redirected = redirectTo(player, target, event.getSource(), damage * fraction);
        event.getContainer().setNewDamage(Math.max(0.0F, damage - redirected));
    }

    private static float redirectTo(ServerPlayer owner, LivingEntity target, DamageSource source, float requested) {
        float healthBefore = target.getHealth();
        float absorptionBefore = target.getAbsorptionAmount();
        float transferable = Math.min(requested, healthBefore + absorptionBefore);
        if (!Float.isFinite(transferable) || transferable <= 0.0F) return 0.0F;

        REDIRECTING.set(new RedirectContext(owner, source));
        try {
            target.hurt(source, transferable);
            return SpiritSummonCombatBalance.absorbedDamage(transferable, healthBefore, absorptionBefore,
                    target.getHealth(), target.getAbsorptionAmount());
        } finally {
            REDIRECTING.remove();
        }
    }

    private static boolean canReceiveRedirect(LivingEntity summon, ServerPlayer owner) {
        return summon.isAlive() && summon.level() == owner.level()
                && summon.distanceToSqr(owner) <= REDIRECT_RANGE_SQUARED
                && !SpiritSummonLifecycle.isSummoning(summon);
    }

    private static List<Mob> findActiveTempSummons(ServerPlayer player) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REDIRECT_RANGE),
                mob -> !(mob instanceof FoxSpiritEntity) && canReceiveRedirect(mob, player)
                        && SpiritSummonEntityHelper.isSpiritSummonOf(mob, player));
    }

    private record RedirectContext(ServerPlayer owner, DamageSource source) {
    }
}
