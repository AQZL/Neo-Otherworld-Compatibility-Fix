package com.tensura_tno.mixin.client;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.crypticdev.stextras.handler.HandlePrestigeListeners", remap = false)
public class STExtrasSilkTouchMiningFixMixin {
    @ModifyArg(
            method = "isSilkTouchLikeEffect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerPlayer;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;getDrops(Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;",
                    remap = true),
            index = 0,
            require = 2,
            allow = 2,
            remap = false)
    private static LootParams.Builder tensuraTno$isolateLootRoll(LootParams.Builder original) {
        return new LootParams.Builder(original.getLevel())
                .withParameter(LootContextParams.ORIGIN, original.getParameter(LootContextParams.ORIGIN))
                .withParameter(LootContextParams.TOOL, original.getParameter(LootContextParams.TOOL))
                .withOptionalParameter(LootContextParams.THIS_ENTITY,
                        original.getOptionalParameter(LootContextParams.THIS_ENTITY))
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY,
                        original.getOptionalParameter(LootContextParams.BLOCK_ENTITY));
    }

    @Redirect(
            method = "isSilkTouchLikeEffect",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;remove(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;",
                    remap = true),
            require = 0,
            remap = false)
    private static Object tensuraTno$keepEmptyEnchantments(
            ItemStack stack, DataComponentType<?> ignoredComponent) {
        return stack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }
}
