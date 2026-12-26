package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.TensuraTNOMod;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public class SummonAffinityEventHandler {
    private static final int SCAN_INTERVAL = 20;

    @SubscribeEvent
    public static void onMobEffectApply(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (entity instanceof Player) return;

        if (!isFoxSpiritSummon(entity)) return;

        MobEffectInstance effectInstance = event.getEffectInstance();
        if (effectInstance != null && effectInstance.getEffect().equals(TensuraMobEffects.MIND_CONTROL)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof LivingEntity living)) return;
        if (living instanceof Player) return;

        if (living.tickCount % SCAN_INTERVAL != 0) return;

        if (!isFoxSpiritSummon(living)) return;

        Holder<MobEffect> mindControl = TensuraMobEffects.MIND_CONTROL;
        if (living.hasEffect(mindControl)) {
            living.removeEffect(mindControl);
        }
    }

    private static boolean isFoxSpiritSummon(LivingEntity entity) {
        Player owner = findOwner(entity);
        if (owner == null) return false;
        return FoxSpiritSummonBonus.isFoxSpiritRace(owner);
    }

    private static Player findOwner(LivingEntity entity) {
        try {
            IExistence existence = TensuraStorages.getExistenceFrom(entity);
            UUID summonerUUID = existence.getSummoner();
            if (summonerUUID != null && entity.level() instanceof ServerLevel sl) {
                Entity owner = sl.getEntity(summonerUUID);
                if (owner instanceof Player player) return player;
            }
        } catch (Exception ignored) {
        }

        if (entity instanceof net.minecraft.world.entity.OwnableEntity ownable) {
            UUID ownerUUID = ownable.getOwnerUUID();
            if (ownerUUID != null && entity.level() instanceof ServerLevel sl) {
                Entity owner = sl.getEntity(ownerUUID);
                if (owner instanceof Player player) return player;
            }
        }

        return null;
    }
}
