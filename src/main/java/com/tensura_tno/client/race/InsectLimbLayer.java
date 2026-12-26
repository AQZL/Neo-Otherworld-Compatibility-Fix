package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.client.race.InsectLimbAnimation.Rig;
import com.tensura_tno.race.InsectForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import org.joml.Matrix4f;
import org.joml.Matrix3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;
import software.bernie.geckolib.util.RenderUtil;

import java.util.IdentityHashMap;
import java.util.Map;

public final class InsectLimbLayer extends GeoObjectRenderer<InsectLimbLayer.Avatar> {
    private static final InsectLimbLayer MANTIS = new InsectLimbLayer(Rig.MANTIS);
    private static final InsectLimbLayer BEETLE = new InsectLimbLayer(Rig.BEETLE);
    private static final InsectLimbLayer SCORPION = new InsectLimbLayer(Rig.SCORPION);
    private static final Map<Player, Avatar> PLAYERS = new IdentityHashMap<>();
    private static final int GHOST = Color.ofRGBA(255, 255, 255, 38).argbInt();
    private final Rig rig;
    private final InsectAccessoryLayer.Parts parts;
    private final ResourceLocation texture;
    private final Matrix3f modelRenderNormal = new Matrix3f();
    private BakedGeoModel checked;
    private boolean complete;

    static final class Avatar extends RacePlayerAnimatable {
        final InsectLimbLayer layer;
        final InsectLimbAnimation animation;
        final Matrix4f left = new Matrix4f(), right = new Matrix4f();
        InsectLegPose leftLeg = InsectLegPose.REST, rightLeg = InsectLegPose.REST;
        PlayerModel<?> skin;
        boolean grips;

        Avatar(Player player, InsectLimbLayer layer) {
            super(player);
            this.layer = layer;
            animation = new InsectLimbAnimation(player, layer.rig);
        }

        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            animation.register(this, controllers);
        }
    }

    private InsectLimbLayer(Rig rig) {
        super(new GeoModel<>() {
            @Override public ResourceLocation getModelResource(Avatar a) { return a.layer.parts.model(); }
            @Override public ResourceLocation getAnimationResource(Avatar a) { return a.layer.parts.animations(); }
            @Override public ResourceLocation getTextureResource(Avatar a) { return a.layer.texture; }
        });
        this.rig = rig;
        parts = new InsectAccessoryLayer.Parts(rig.name, switch (rig) {
            case MANTIS -> InsectForm.MANTIS_INSECTAR;
            case BEETLE -> InsectForm.BEETLE_INSECTAR;
            case SCORPION -> InsectForm.SCORPION_INSECTAR;
            default -> throw new IllegalArgumentException(rig.name);
        });
        texture = ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "textures/entity/" + rig.name + ".png");
    }

    static void forget(Player player) { PLAYERS.remove(player); }

    private static InsectLimbLayer current(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || player.isSpectator()) return null;
        var layer = switch (InsectForm.of(player)) {
            case MANTIS_INSECTAR -> MANTIS;
            case BEETLE_INSECTAR -> BEETLE;
            case SCORPION_INSECTAR -> SCORPION;
            default -> null;
        };
        return layer != null && layer.available() ? layer : null;
    }

    private boolean available() {
        var baked = GeckoLibCache.getBakedModels().get(parts.model());
        if (baked == null || !GeckoLibCache.getBakedAnimations().containsKey(parts.animations())) return false;
        if (baked != checked) {
            checked = baked;
            complete = true;
            for (String name : new String[]{"torso", "hips", "head", "left_grip", "right_grip", "left_greave", "right_greave",
                    "left_tarsus", "right_tarsus",
                    rig.winged ? "left_brachium" : "left_palp", rig.winged ? "right_brachium" : "right_palp"}) {
                if (baked.getBone(name).isEmpty()) complete = false;
            }
        }
        return complete;
    }

    public static boolean appliesTo(AbstractClientPlayer player) { return current(player) != null; }

    public static boolean replacesElytra(AbstractClientPlayer player) {
        var layer = current(player);
        return layer != null && layer.rig.winged && layer.parts.replacesElytra(player,
                layer == BEETLE ? "elytron" : "forewing");
    }

    public static boolean renderHand(Player player, ModelPart arm, boolean left,
                              PoseStack pose, MultiBufferSource buffers, int light) {
        var layer = current(player);
        return layer != null && InsectArm.render(layer, layer.rig, arm, left, pose, buffers, light);
    }

    public static void renderPlayer(AbstractClientPlayer player, PlayerModel<?> skin, PoseStack pose,
                                    MultiBufferSource buffers, int light, float partial) {
        var layer = current(player);
        if (layer == null || !skin.body.visible) return;
        var avatar = PLAYERS.get(player);
        if (avatar == null || avatar.layer != layer) {
            avatar = new Avatar(player, layer);
            PLAYERS.put(player, avatar);
        }
        avatar.skin = skin;
        avatar.grips = false;
        var client = Minecraft.getInstance();
        boolean ghost = player.isInvisible() && !player.isInvisibleTo(client.player);
        RenderType type = !player.isInvisible() || ghost ? RenderType.entityTranslucent(layer.texture)
                : client.shouldEntityAppearGlowing(player) ? RenderType.outline(layer.texture) : null;
        if (type == null) return;
        var baked = layer.model.getBakedModel(layer.parts.model());
        var state = new AnimationState<>(avatar, 0, 0, partial, false);
        RacePlayerAnimatable.syncClock(state);
        layer.model.handleAnimations(avatar, avatar.getInstanceId(), state, partial);
        if (skin.crouching && !skin.riding) {
            var bones = layer.model.getAnimationProcessor();
            avatar.leftLeg = InsectLegPose.crouch(bones.getBone("left_tarsus"), 2 / .9375f + skin.leftLeg.y - 12);
            avatar.rightLeg = InsectLegPose.crouch(bones.getBone("right_tarsus"), 2 / .9375f + skin.rightLeg.y - 12);
        } else avatar.leftLeg = avatar.rightLeg = InsectLegPose.REST;
        layer.reRender(baked, pose, buffers, avatar, type, buffers.getBuffer(type), partial, light,
                LivingEntityRenderer.getOverlayCoords(player, 0), ghost ? GHOST : -1);
        avatar.grips = true;
    }

    @Override public void preRender(PoseStack pose, Avatar a, BakedGeoModel baked, MultiBufferSource buffers,
                                    VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
        objectRenderTranslations.set(pose.last().pose());
        modelRenderNormal.set(pose.last().normal());
    }

    @Override public void renderRecursively(PoseStack pose, Avatar a, GeoBone bone, RenderType type,
                                            MultiBufferSource buffers, VertexConsumer buffer, boolean reRender,
                                            float partial, int light, int overlay, int color) {
        String name = bone.getName();
        Player p = a.player;
        boolean arm = name.equals("right_palp") || name.equals("left_palp")
                || name.equals("right_brachium") || name.equals("left_brachium");
        boolean leg = name.equals("left_femur") || name.equals("right_femur")
                || name.equals("left_haunch") || name.equals("right_haunch");
        boolean grip = name.equals("right_grip") || name.equals("left_grip");
        boolean head = name.equals("head");
        boolean torso = name.equals("torso");
        boolean hips = name.equals("hips");
        if (head && (!a.skin.head.visible || !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty())) return;
        if (p.isSleeping() && (name.equals("mantle") || name.equals("sacrum") || name.startsWith("dorsal_"))) return;
        if (name.equals("sacrum") && p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        if (name.startsWith("dorsal_") && !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return;
        float bend = switch (name) {
            case "left_femur", "left_haunch" -> a.leftLeg.thigh();
            case "right_femur", "right_haunch" -> a.rightLeg.thigh();
            case "left_greave" -> a.leftLeg.knee();
            case "right_greave" -> a.rightLeg.knee();
            case "left_tarsus" -> a.leftLeg.ankle();
            case "right_tarsus" -> a.rightLeg.ankle();
            default -> 0;
        };
        boolean transform = torso || hips || head || arm || bend != 0 || (leg && a.skin.riding);
        if (transform) pose.pushPose();
        try {
            if (head) {
                pose.last().pose().set(objectRenderTranslations);
                pose.last().normal().set(modelRenderNormal);
                bind(pose, a.skin.head);
            } else if (torso) bind(pose, a.skin.body);
            else if (hips) {
                pose.translate(0, (a.skin.rightLeg.y + 12) / 16f, a.skin.rightLeg.z / 16f);
                pose.scale(-1, -1, 1);
            } else if (leg && a.skin.riding) {
                var thigh = name.startsWith("left_") ? a.skin.leftLeg : a.skin.rightLeg;
                RenderUtil.translateToPivotPoint(pose, bone);
                pose.mulPose(Axis.YP.rotation(-thigh.yRot));
                pose.mulPose(Axis.XP.rotation(-thigh.xRot));
                RenderUtil.translateAwayFromPivotPoint(pose, bone);
            } else if (bend != 0) {
                pose.translate(0, bone.getPosY() / 16, bone.getPosZ() / 16);
                RenderUtil.translateToPivotPoint(pose, bone);
                pose.mulPose(Axis.XP.rotation(bend));
                RenderUtil.translateAwayFromPivotPoint(pose, bone);
                pose.translate(0, -bone.getPosY() / 16, -bone.getPosZ() / 16);
            } else if (arm) {
                if (a.animation.mirrorArms()) pose.scale(-1, 1, 1);
                aim(pose, a, bone, name.startsWith("left_"));
            }
            if (grip) {
                boolean left = name.equals("left_grip") != a.animation.mirrorArms();
                Matrix4f target = left ? a.left : a.right;
                target.set(objectRenderTranslations).invert().mul(pose.last().pose());
                target.translate(bone.getPivotX() / 16, bone.getPivotY() / 16, bone.getPivotZ() / 16);
                target.scale(a.animation.mirrorArms() ? 1 : -1, -1, 1);
            }
            super.renderRecursively(pose, a, bone, type, buffers, buffer, reRender, partial, light, overlay, color);
        } finally {
            if (transform) pose.popPose();
        }
    }

    private static void bind(PoseStack pose, ModelPart part) {
        part.translateAndRotate(pose);
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5f, 0);
    }

    private void aim(PoseStack pose, Avatar a, GeoBone bone, boolean left) {
        var use = a.player.isUsingItem() ? a.player.getUseItem().getUseAnimation() : UseAnim.NONE;
        if (use != UseAnim.BOW && use != UseAnim.CROSSBOW && use != UseAnim.SPEAR && use != UseAnim.SPYGLASS
                && !MouthItemPlayer.charged(a.player.getMainHandItem()) && !MouthItemPlayer.charged(a.player.getOffhandItem())) return;
        var arm = left ? a.skin.leftArm : a.skin.rightArm;
        RenderUtil.translateToPivotPoint(pose, bone);
        pose.mulPose(Axis.YP.rotation(-arm.yRot + (left ? 1 : -1) * .32f));
        pose.mulPose(Axis.XP.rotation(-arm.xRot - (rig == Rig.MANTIS ? .9f : .43f)));
        RenderUtil.translateAwayFromPivotPoint(pose, bone);
    }

    public static boolean translateToGrip(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose) {
        var avatar = PLAYERS.get(player);
        if (avatar == null || !avatar.grips || current(player) != avatar.layer) return false;
        boolean left = arm == HumanoidArm.LEFT;
        pose.mulPose(left ? avatar.left : avatar.right);

        pose.translate((left ? -1 : 1) / 16f, -.625f, .125f);
        return true;
    }
}
