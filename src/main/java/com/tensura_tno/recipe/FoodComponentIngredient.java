package com.tensura_tno.recipe;

import com.mojang.serialization.MapCodec;
import com.tensura_tno.registry.TensuraTNOIngredients;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

public record FoodComponentIngredient() implements ICustomIngredient {
    public static final MapCodec<FoodComponentIngredient> CODEC =
            MapCodec.unit(FoodComponentIngredient::new);

    @Override
    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return BuiltInRegistries.ITEM.stream()
                .map(Item::getDefaultInstance)
                .filter(this::test);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return TensuraTNOIngredients.FOOD_COMPONENT.get();
    }
}
