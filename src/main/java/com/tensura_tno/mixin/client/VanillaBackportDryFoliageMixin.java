package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.client.compat.VanillaBackportDryFoliage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = VanillaBackportDryFoliage.TARGET, remap = false)
public abstract class VanillaBackportDryFoliageMixin {
    @WrapMethod(method = "getAverageDryFoliageColor(Lnet/minecraft/core/BlockPos;)I", require = 0, remap = false)
    private static int tensuraTno$dryFoliage(BlockPos pos, Operation<Integer> original) {
        var colors = VanillaBackportDryFoliage.registered();
        if (colors == null || pos == null) return original.call(pos);
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return original.call(pos);
        return colors.color(level, pos, level.getBiome(pos));
    }
}
