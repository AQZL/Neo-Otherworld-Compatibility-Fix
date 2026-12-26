package com.tensura_tno.item;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Optional;

public class TnoBowlFoodItem extends Item {
    public TnoBowlFoodItem(FoodProperties food) {
        super(new Item.Properties().stacksTo(16).food(new FoodProperties(
                food.nutrition(),
                food.saturation(),
                food.canAlwaysEat(),
                food.eatSeconds(),
                Optional.of(Items.BOWL.getDefaultInstance()),
                food.effects()
        )));
    }
}
