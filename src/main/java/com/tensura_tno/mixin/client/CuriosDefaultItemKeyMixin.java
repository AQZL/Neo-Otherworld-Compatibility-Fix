package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "top.theillusivec4.curios.common.capability.CurioInventoryCapability", remap = false)
public abstract class CuriosDefaultItemKeyMixin {
    @Unique
    private static final Map<Item, Map.Entry<DataComponentMap, String>> tensuraTno$defaultKeys = new IdentityHashMap<>();

    @WrapOperation(
            method = {"findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;",
                    "findCurios(Lnet/minecraft/world/item/Item;)Ljava/util/List;"},
            at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/Curios;itemCacheKey(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;"),
            require = 0, remap = false)
    private String tensuraTno$defaultItemKey(ItemStack stack, Operation<String> original) {
        if (!RenderSystem.isOnRenderThread() || stack.isEmpty() || !stack.isComponentsPatchEmpty()) {
            return original.call(stack);
        }
        Item item = stack.getItem();
        DataComponentMap prototype = stack.getPrototype();
        var cached = tensuraTno$defaultKeys.get(item);
        if (cached != null && cached.getKey() == prototype) {
            return cached.getValue();
        }
        String key = original.call(stack);
        if (tensuraTno$defaultKeys.size() >= 1024) tensuraTno$defaultKeys.clear();
        tensuraTno$defaultKeys.put(item, Map.entry(prototype, key));
        return key;
    }
}
