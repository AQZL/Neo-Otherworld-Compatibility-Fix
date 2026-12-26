package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.compat.toolswap.SwapClick;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.toolswapper.ToolSwapperUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = ToolSwapperUpgradeWrapper.class, remap = false)
abstract class BackpackToolSwapperMixin {
    @WrapMethod(method = "onBlockClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z")
    private boolean tnoToolSwap$onBlockClick(Player player, BlockPos pos, Operation<Boolean> original) {
        if (SwapClick.isFinishing(player, pos)) {
            return false;
        }

        ItemStack previous = player.getMainHandItem();
        boolean handled = original.call(player, pos);

        if (handled && previous != player.getMainHandItem()) {
            SwapClick.didSwap(player, pos);
        }
        return handled;
    }
}
