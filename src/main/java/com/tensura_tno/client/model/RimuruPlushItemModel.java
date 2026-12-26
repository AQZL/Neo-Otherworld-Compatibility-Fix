package com.tensura_tno.client.model;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.item.RimuruPlushItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.loading.math.MathValue;

import java.util.List;

public class RimuruPlushItemModel extends RimuruPlushModel<RimuruPlushItem> {
    private final ResourceLocation itemModel;
    private final String animationPrefix;

    public RimuruPlushItemModel() {
        this("rimuru_plush", "animation.rimuru_tempest.");
    }

    public RimuruPlushItemModel(String assetName, String animationPrefix) {
        super(assetName);
        itemModel = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "geo/item/" + assetName + ".geo.json");
        this.animationPrefix = animationPrefix;
    }

    @Override
    public ResourceLocation getModelResource(RimuruPlushItem item) {
        return itemModel;
    }

    @Override
    public void handleAnimations(RimuruPlushItem item, long instanceId,
                                 AnimationState<RimuruPlushItem> state, float partialTick) {
        applyStaticPose(item, state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE));
    }

    protected void applyStaticPose(RimuruPlushItem item, ItemDisplayContext context) {
        String pose = context == ItemDisplayContext.GUI
                ? "inventory_pose" : "held_pose";
        var animation = getAnimation(item, animationPrefix + pose);

        for (var animated : animation.boneAnimations()) {
            var bone = getAnimationProcessor().getBone(animated.boneName());
            if (bone == null) continue;
            var initial = bone.getInitialSnapshot();
            var rotation = animated.rotationKeyFrames();
            var position = animated.positionKeyFrames();
            var scale = animated.scaleKeyFrames();
            bone.updateRotation(initial.getRotX() + value(rotation.xKeyframes()),
                    initial.getRotY() + value(rotation.yKeyframes()), initial.getRotZ() + value(rotation.zKeyframes()));
            bone.updatePosition(value(position.xKeyframes()), value(position.yKeyframes()), value(position.zKeyframes()));
            bone.updateScale(value(scale.xKeyframes()), value(scale.yKeyframes()), value(scale.zKeyframes()));
        }
    }

    private static float value(List<Keyframe<MathValue>> frames) {
        return (float) frames.getFirst().endValue().get();
    }
}
