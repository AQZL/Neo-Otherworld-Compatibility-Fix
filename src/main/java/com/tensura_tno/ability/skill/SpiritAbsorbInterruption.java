package com.tensura_tno.ability.skill;

import com.tensura_tno.TensuraTNOMod;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class SpiritAbsorbInterruption {
    private static final String WATCH_UNTIL = "tensura_tno_absorb_watch_until";
    private static final String DAMAGE_REVISION = "tensura_tno_absorb_damage_revision";

    private SpiritAbsorbInterruption() {}

    public static long watch(LivingEntity entity) {
        entity.getPersistentData().putLong(WATCH_UNTIL, entity.level().getGameTime() + 5);
        return entity.getPersistentData().getLong(DAMAGE_REVISION);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getAmount() <= 0) return;
        var tag = entity.getPersistentData();
        if (tag.contains(WATCH_UNTIL) && tag.getLong(WATCH_UNTIL) >= entity.level().getGameTime()) {
            tag.putLong(DAMAGE_REVISION, tag.getLong(DAMAGE_REVISION) + 1);
        }
    }
}
