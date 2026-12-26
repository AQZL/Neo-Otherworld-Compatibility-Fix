package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

@Pseudo
@Mixin(targets = "twilightforest.compat.curios.CuriosCompat", remap = false)
public abstract class TwilightForestCuriosCharmMixin {
    @WrapOperation(
            method = "findAndConsumeCurio(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At(value = "INVOKE",
                    target = "Ljava/util/Optional;flatMap(Ljava/util/function/Function;)Ljava/util/Optional;"),
            remap = false, require = 1, allow = 1)
    private static Optional<?> tensuraTno$findCurrentCharm(
            Optional<ICuriosItemHandler> inventory,
            Function<ICuriosItemHandler, Optional<?>> cachedLookup,
            Operation<Optional<?>> original, Item charm, Player player) {
        Function<ICuriosItemHandler, Optional<?>> currentLookup = handler ->
                handler.findFirstCurio(stack -> !stack.isEmpty() && stack.is(charm));
        return original.call(inventory, currentLookup);
    }
}
