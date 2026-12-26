package com.tensura_tno.mixin.client;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.iafenvoy.iceandfire.entity.HippocampusEntity", remap = false)
public abstract class IceAndFireHippocampusDeathDropsMixin {
    @Redirect(method = "dropEquipment()V",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/world/SimpleContainer;getItem(I)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private ItemStack tensuraTno$takeDeathDrop(SimpleContainer inventory, int slot) {
        return inventory.removeItemNoUpdate(slot);
    }

    @Redirect(method = "dropEquipment()V",
            at = @At(value = "INVOKE", target =
                    "Lcom/iafenvoy/iceandfire/entity/HippocampusEntity;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"),
            remap = false, require = 1, allow = 1)
    private ItemEntity tensuraTno$skipExtraChestDrop(@Coerce Object hippocampus, ItemLike item) {
        return null;
    }
}
