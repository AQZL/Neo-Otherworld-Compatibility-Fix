package com.tensura_tno.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.benji.netherman.client.model.AzazelGuideBookModel", remap = false)
public abstract class AzazelGuideBookChineseTextureMixin {
    @Unique
    private static final ResourceLocation tensuraTno$CHINESE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("tensura_tno", "textures/entity/azazel_guide_book_entity.png");

    @Inject(method = {
            "getTextureResource(Lcom/benji/netherman/common/entity/AzazelGuideBookEntity;)Lnet/minecraft/resources/ResourceLocation;",
            "getTextureResource(Lcom/benji/netherman/entity/AzazelGuideBookEntity;)Lnet/minecraft/resources/ResourceLocation;"
    }, at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void tensura_tno$useChineseTexture(CallbackInfoReturnable<ResourceLocation> cir) {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        if ("zh_cn".equals(language) || "zh_tw".equals(language) || "zh_hk".equals(language)) {
            cir.setReturnValue(tensuraTno$CHINESE_TEXTURE);
        }
    }
}
