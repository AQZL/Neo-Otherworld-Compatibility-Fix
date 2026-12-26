package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.TensuraTNOCompatConfig;
import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.ability.skill.HumanFormSkill;
import com.tensura_tno.race.MerfolkTailColor;
import com.tensura_tno.race.RaceModelFamily;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.Color;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID, value = Dist.CLIENT)
public final class MerfolkTailLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation MODEL = asset("geo/entity/player_merfolk_tail.geo.json");
    private static final ResourceLocation ANIMATIONS = asset("animations/entity/player_merfolk_tail.animation.json");
    private static final Color GHOST = Color.ofRGBA(255, 255, 255, 38);
    private final TailRenderer renderer = new TailRenderer();

    private final Map<AbstractClientPlayer, MerfolkTail> tails = new WeakHashMap<>();

    public MerfolkTailLayer(PlayerRenderer parent) {
        super(parent);
    }

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, path);
    }

    public static boolean appliesTo(Player player) {
        if (!TensuraTNOCompatConfig.isRacePlayerModelsEnabled() || player.isSpectator()) return false;
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null || RaceModelFamily.of(race.getRaceId()) != RaceModelFamily.MERFOLK) return false;
        var scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getModifier(HumanFormSkill.HUMAN_FORM_SCALE) != null) return false;

        return GeckoLibCache.getBakedModels().containsKey(MODEL)
                && GeckoLibCache.getBakedAnimations().containsKey(ANIMATIONS);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hideLegs(RenderPlayerEvent.Pre event) {
        var model = event.getRenderer().getModel();
        if (!model.body.visible || !appliesTo(event.getEntity())) return;
        model.leftLeg.visible = model.rightLeg.visible = false;
        model.leftPants.visible = model.rightPants.visible = false;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        var model = getParentModel();
        if (!model.body.visible || model.leftLeg.visible || model.rightLeg.visible || !appliesTo(player)) return;
        Minecraft client = Minecraft.getInstance();
        boolean ghost = player.isInvisible() && !player.isInvisibleTo(client.player);
        var race = RaceAPI.getRaceFrom(player).getRace().orElse(null);
        if (race == null) return;
        ResourceLocation texture = MerfolkTailTexture.resolve(MerfolkTailColor.read(race.getTag()));
        RenderType type;
        if (!player.isInvisible()) type = RenderType.entityCutoutNoCull(texture);
        else if (ghost) type = RenderType.entityTranslucent(texture);
        else if (client.shouldEntityAppearGlowing(player)) type = RenderType.outline(texture);
        else return;

        MerfolkTail tail = tails.computeIfAbsent(player, ignored -> new MerfolkTail());
        tail.update(player, model.riding, model.crouching, amount);
        tail.overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        tail.ghost = ghost;
        tail.texture = texture;
        pose.pushPose();
        try {
            model.body.translateAndRotate(pose);
            pose.translate(0, 12 / 16f, 0);
            if (model.body.xRot != 0) pose.mulPose(com.mojang.math.Axis.XP.rotation(-model.body.xRot));
            pose.scale(-1, -1, 1);
            pose.translate(0, -12 / 16f, 0);

            renderer.render(pose, tail, buffers, type, buffers.getBuffer(type), light, partial);
        } finally {
            pose.popPose();
        }
    }

    private static final class TailModel extends GeoModel<MerfolkTail> {
        @Override public ResourceLocation getModelResource(MerfolkTail tail) { return MODEL; }
        @Override public ResourceLocation getTextureResource(MerfolkTail tail) { return tail.texture; }
        @Override public ResourceLocation getAnimationResource(MerfolkTail tail) { return ANIMATIONS; }
    }

    private static final class TailRenderer extends GeoObjectRenderer<MerfolkTail> {
        TailRenderer() { super(new TailModel()); }

        @Override public int getPackedOverlay(MerfolkTail tail, float u, float partial) { return tail.overlay; }
        @Override public Color getRenderColor(MerfolkTail tail, float partial, int light) { return tail.ghost ? GHOST : Color.WHITE; }

        @Override
        public void preRender(PoseStack pose, MerfolkTail tail, BakedGeoModel model, MultiBufferSource buffers,
                              VertexConsumer buffer, boolean reRender, float partial, int light, int overlay, int color) {
            objectRenderTranslations.set(pose.last().pose());
        }
    }
}
