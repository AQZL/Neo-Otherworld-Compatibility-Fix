package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tensura_tno.client.localization.GreatSageShaderLocalization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.CeremonyScene", remap = false)
public abstract class GreatSageCeremonyShaderLocalizationMixin {
    @ModifyArg(method = "onRegisterShaders", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ShaderInstance;<init>(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V",
            remap = true), index = 0, remap = false, require = 0)
    private static ResourceProvider tensuraTno$localizedCeremonyGlyphs(ResourceProvider original) {
        return GreatSageShaderLocalization.providerForReload(original, GreatSageShaderLocalization.Group.CEREMONY);
    }

    @ModifyExpressionValue(method = "paint", at = @At(value = "FIELD",
            target = "Ldev/dedek/greatsage/client/CeremonyScene;ATLAS:Lnet/minecraft/resources/ResourceLocation;",
            remap = false), remap = false, require = 0)
    private static ResourceLocation tensuraTno$loadedCeremonyAtlas(ResourceLocation original) {
        return GreatSageShaderLocalization.loadedAtlas(original);
    }
}
