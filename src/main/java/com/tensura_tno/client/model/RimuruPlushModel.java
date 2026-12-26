package com.tensura_tno.client.model;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.client.renderer.RimuruPlushRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

public class RimuruPlushModel<T extends GeoAnimatable> extends GeoModel<T> {
    private final ResourceLocation model;
    private final ResourceLocation texture;
    private final ResourceLocation animations;

    public RimuruPlushModel() {
        this("rimuru_plush");
    }

    public RimuruPlushModel(String assetName) {
        model = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "geo/block/" + assetName + ".geo.json");
        texture = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/block/" + assetName + ".png");
        animations = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "animations/block/" + assetName + ".animation.json");
    }

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return animations;
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture) {
        return RimuruPlushRenderTypes.plush(texture);
    }
}
