package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.TensuraTNOMod;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.magic.spiritual.SpiritualMagic.SpiritLevel;
import io.github.manasmods.tensura.block.entity.PrayingPathBlockEntity;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.spirit.ISpiritWielder;
import java.util.EnumSet;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = PrayingPathBlockEntity.class, remap = false)
public abstract class PrayingPathAdvancementMixin {
    @Unique
    private static final ResourceLocation tensuraTno$sixGreaterSpirits =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "six_greater_spirits");

    @WrapMethod(method = "rollSpirits(Lnet/minecraft/server/level/ServerPlayer;)V", remap = false)
    private static void tensuraTno$checkPrayer(ServerPlayer player, Operation<Void> original) {
        ISpiritWielder spirits = TensuraStorages.getSpiritFrom(player);
        EnumSet<Element> candidates = EnumSet.noneOf(Element.class);
        for (Element element : Element.values()) {
            if (element.isElemental() && spirits.getSpiritLevelId(element) < SpiritLevel.GREATER.getId()) {
                candidates.add(element);
            }
        }

        original.call(player);

        candidates.removeIf(element -> spirits.getSpiritLevel(element) != SpiritLevel.GREATER);
        if (candidates.size() < 6) return;

        AdvancementHolder advancement = player.serverLevel().getServer().getAdvancements().get(tensuraTno$sixGreaterSpirits);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "trigger");
        }
    }
}
