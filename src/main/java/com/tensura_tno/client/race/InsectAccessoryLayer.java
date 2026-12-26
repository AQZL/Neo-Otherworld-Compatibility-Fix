package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.GeckoLibCache;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

public abstract class InsectAccessoryLayer<T extends RacePlayerAnimatable> extends PlayerAccessoryLayer<T> {
    InsectAccessoryLayer(PlayerRenderer parent, Parts parts) { super(parent, parts.name); }

    record Parts(String name, InsectForm form, ResourceLocation model, ResourceLocation animations) {
        Parts(String name, InsectForm form) {
            this(name, form,
                    ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "geo/entity/" + name + ".geo.json"),
                    ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "animations/entity/" + name + ".animation.json"));
        }

        boolean appliesTo(Player player) {
            if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || InsectForm.of(player) != form) return false;
            var baked = GeckoLibCache.getBakedModels().get(model);
            return baked != null && GeckoLibCache.getBakedAnimations().containsKey(animations)
                    && baked.getBone("left_greave").isPresent() && baked.getBone("right_greave").isPresent();
        }

        boolean replacesElytra(Player player, String frontWing) {
            if (!appliesTo(player) || player.isSleeping()) return false;
            var viewer = Minecraft.getInstance().player;
            if (player.isInvisible() && (viewer == null || player.isInvisibleTo(viewer))) return false;
            var baked = GeckoLibCache.getBakedModels().get(model);
            return baked != null && baked.getBone("left_" + frontWing).isPresent() && baked.getBone("right_" + frontWing).isPresent()
                    && baked.getBone("left_hindwing").isPresent() && baked.getBone("right_hindwing").isPresent();
        }
    }

    static class WingedAccessories extends RacePlayerAnimatable {
        private final InsectFlight flight;
        private final RawAnimation rest, beat;

        WingedAccessories(Player player, InsectFlight flight, RawAnimation rest, RawAnimation beat) {
            super(player);
            this.flight = flight;
            this.rest = rest;
            this.beat = beat;
        }

        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "accessories", 1, state -> {
                flight.update(player);
                return state.setAndContinue(flight.flying() ? beat : rest);
            }));
        }
    }

    float leggingsDepth() { return 0.75f; }

    @Override boolean shouldRenderBone(T accessory, String name) {
        if (!name.endsWith("_greave_spur")) return true;
        Player player = accessory.getPlayer();
        return !(player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ArmorItem)
                && !(player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem);
    }

    @Override void fitLeg(PoseStack pose, T accessory) {
        Player player = accessory.getPlayer();
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ArmorItem) pose.scale(1, 1, leggingsDepth());
        else if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem) pose.scale(1, 1, 0.82f);
    }

    private static final ModelPart RIGHT = thigh(0, 16, 0), LEFT = thigh(16, 48, 0);
    private static final ModelPart RIGHT_PANTS = thigh(0, 32, 0.25f), LEFT_PANTS = thigh(0, 48, 0.25f);

    private static ModelPart thigh(int u, int v, float grow) {
        var cube = new ModelPart.Cube(u, v, -2, -grow / 2, -2, 4, 6, 4, grow, grow / 2, grow,
                false, 64, 64, EnumSet.allOf(Direction.class));
        return new ModelPart(List.of(cube), Map.of());
    }

    public static void renderThighs(PlayerModel<?> model, PoseStack pose, VertexConsumer vertices,
                                   int light, int overlay, int color) {
        draw(RIGHT, model.rightLeg, pose, vertices, light, overlay, color);
        draw(LEFT, model.leftLeg, pose, vertices, light, overlay, color);
        draw(RIGHT_PANTS, model.rightPants, pose, vertices, light, overlay, color);
        draw(LEFT_PANTS, model.leftPants, pose, vertices, light, overlay, color);
    }

    private static void draw(ModelPart thigh, ModelPart leg, PoseStack pose, VertexConsumer vertices,
                             int light, int overlay, int color) {
        if (!leg.visible || leg.skipDraw) return;
        thigh.copyFrom(leg);
        thigh.render(pose, vertices, light, overlay, color);
    }
}
