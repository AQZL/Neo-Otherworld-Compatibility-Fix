package com.tensura_tno.registry;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.recipe.FoodComponentIngredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class TensuraTNOIngredients {
    private static final DeferredRegister<IngredientType<?>> INGREDIENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, TensuraTNOMod.MOD_ID);

    public static final DeferredHolder<IngredientType<?>, IngredientType<FoodComponentIngredient>> FOOD_COMPONENT =
            INGREDIENTS.register("food_component", () -> new IngredientType<>(FoodComponentIngredient.CODEC));

    private TensuraTNOIngredients() {}

    public static void register(IEventBus modBus) {
        INGREDIENTS.register(modBus);
    }
}
