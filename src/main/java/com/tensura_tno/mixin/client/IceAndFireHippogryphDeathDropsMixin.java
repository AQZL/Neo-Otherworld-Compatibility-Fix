package com.tensura_tno.mixin.client;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.iafenvoy.iceandfire.entity.HippogryphEntity", remap = false)
public abstract class IceAndFireHippogryphDeathDropsMixin extends TamableAnimal {
    protected IceAndFireHippogryphDeathDropsMixin(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Redirect(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/world/SimpleContainer;getItem(I)Lnet/minecraft/world/item/ItemStack;"),
            require = 1, allow = 1)
    private ItemStack tensuraTno$takeDeathDrop(SimpleContainer inventory, int slot) {
        return this.dead ? inventory.removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }
}
