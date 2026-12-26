package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tensura_tno.compat.BackpackIngredientCompat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Ingredient.class)
public abstract class BackpackIngredientMatchingMixin {
    @ModifyReturnValue(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"))
    private boolean tensura_tno$matchPlainBackpacks(boolean original, ItemStack stack) {
        return original || BackpackIngredientCompat.matchesPlainBackpack((Ingredient) (Object) this, stack);
    }
}
