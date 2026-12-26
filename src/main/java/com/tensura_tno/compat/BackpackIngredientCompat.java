package com.tensura_tno.compat;

import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;

public final class BackpackIngredientCompat {
    private BackpackIngredientCompat() {
    }

    public static boolean matchesPlainBackpack(Ingredient ingredient, @Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BackpackItem)
                || ingredient.isCustom()) {
            return false;
        }

        for (ItemStack representative : ingredient.getItems()) {
            if (representative.is(stack.getItem()) && representative.getComponentsPatch().isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
