package com.tensura_tno.mixin.client;

import com.tensura_tno.client.compat.XaeroBiomeSamples;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.map.biome.BiomeColorCalculator", remap = false)
public abstract class XaeroBiomeColorCalculatorMixin {
    @Unique
    private static final String TENSURA_TNO$BIOME_COLOR =
            "getBiomeColor(Lnet/minecraft/world/level/ColorResolver;ZLnet/minecraft/core/BlockPos$MutableBlockPos;"
                    + "Lxaero/map/region/MapTile;ILnet/minecraft/core/Registry;Lxaero/map/MapProcessor;)I";
    @Unique
    private final XaeroBiomeSamples tensuraTno$samples = new XaeroBiomeSamples();

    @Inject(method = "prepare(Z)V", at = @At("RETURN"), require = 0, remap = false)
    private void tensuraTno$beginBuffer(boolean blending, CallbackInfo ci) {
        tensuraTno$samples.begin(blending);
    }

    @Redirect(method = TENSURA_TNO$BIOME_COLOR, require = 0, remap = false, at = @At(
            value = "INVOKE", remap = false,
            target = "Lnet/minecraft/core/Registry;get(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;"))
    private Object tensuraTno$lookupBiome(Registry<Biome> registry, ResourceKey<Biome> key) {
        return tensuraTno$samples.lookup(registry, key);
    }

    @Redirect(method = TENSURA_TNO$BIOME_COLOR, require = 0, remap = false, at = @At(
            value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/ColorResolver;getColor(Lnet/minecraft/world/level/biome/Biome;DD)I"))
    private int tensuraTno$sampleColor(ColorResolver resolver, Biome biome, double x, double z) {
        return tensuraTno$samples.sample(resolver, biome, x, z);
    }
}
