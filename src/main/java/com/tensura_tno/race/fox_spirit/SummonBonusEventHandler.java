package com.tensura_tno.race.fox_spirit;

import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.TensuraTNOMod;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.UUID;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public class SummonBonusEventHandler {
    private static final ResourceLocation HP_BONUS_ID = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "fox_spirit_summon_hp_bonus");
    private static final ResourceLocation ATK_BONUS_ID = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "fox_spirit_summon_atk_bonus");

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof LivingEntity summon)) return;

        if (summon instanceof Player) return;

        if (summon instanceof FoxSpiritEntity) return;

        Player owner = findOwner(summon);
        if (owner == null) return;

        float bonus = FoxSpiritSummonBonus.getBonusPercentage(owner);
        if (bonus <= 0.0F) return;

        applyHealthBonus(summon, bonus);

        applyAttackBonus(summon, bonus);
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

    private static void applyHealthBonus(LivingEntity summon, float bonus) {
        AttributeInstance hpAttr = summon.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr == null) return;

        hpAttr.removeModifier(HP_BONUS_ID);

        AttributeModifier modifier = new AttributeModifier(
                HP_BONUS_ID,
                bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        hpAttr.addPermanentModifier(modifier);

        if (summon.getHealth() >= summon.getMaxHealth() - 0.5F) {
            summon.setHealth(summon.getMaxHealth());
        }
    }

    private static void applyAttackBonus(LivingEntity summon, float bonus) {
        AttributeInstance atkAttr = summon.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr == null) return;

        atkAttr.removeModifier(ATK_BONUS_ID);

        AttributeModifier modifier = new AttributeModifier(
                ATK_BONUS_ID,
                bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        atkAttr.addPermanentModifier(modifier);
    }
}
