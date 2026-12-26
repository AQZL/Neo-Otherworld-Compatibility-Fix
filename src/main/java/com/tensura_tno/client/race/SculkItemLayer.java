package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tensura_tno.race.SculkForm;
import io.github.manasmods.tensura.data.TensuraItemTags;
import io.github.manasmods.tensura.item.weapon.ranged.KunaiItem;
import io.github.manasmods.tensura.registry.item.TensuraToolItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.TorchBlock;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

final class SculkItemLayer extends BlockAndItemGeoLayer<SculkPlayer> {
    private final SculkForm form;
    private final float size;

    SculkItemLayer(SculkRenderer renderer, SculkForm form) {
        super(renderer);
        this.form = form;
        size = switch (form) {
            case SCULK_WORM -> .48f;
            case SOUL_SHRIEKER -> .56f;
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR -> .60f;
            case MAGMA_WORM, OVERLOADING_WORM -> .74f;
            case WARDEN, ENFLAMED_ABERRATION, LIGHTNING_ABERRATION -> .79f;
            case VIOLENCE_DEITY -> .90f;
            case SOUL_ABERRATION, DISSONANCE_DEITY -> .85f;
            case REAPER_ABERRATION -> 1;
        };
    }

    @Override protected ItemStack getStackForBone(GeoBone bone, SculkPlayer proxy) {
        var stack = proxy.itemForBone(bone.getName());
        return stack.isEmpty() ? null : stack;
    }

    @Override protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, SculkPlayer proxy,
                                                MultiBufferSource buffers, float partial, int light, int overlay) {
        var player = proxy.getPlayer();
        boolean left = BipedRaceAnimatable.armFor(player.getMainArm(), proxy.heldHand()) == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        var context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        var renderer = Minecraft.getInstance().getItemRenderer();
        var model = renderer.getModel(stack, player.level(), player, player.getId());
        grip(pose, side);
        if (stack.is(Items.SHIELD) || stack.is(TensuraToolItems.ARMORSAURUS_SHIELD.get())
                || stack.is(TensuraToolItems.TEMPEST_SCALE_SHIELD.get())) {
            context = ItemDisplayContext.NONE;
            shield(pose, stack);
        } else {
            orient(pose, stack, side, proxy, model.isGui3d());
        }
        renderer.render(stack, context, left, pose, buffers, light, overlay, model);
    }

    private void grip(PoseStack pose, int side) {
        switch (form) {
            case SOUL_ABERRATION, DISSONANCE_DEITY -> pose.translate(-side / 16f, 0, 1.3f / 16);
            case REAPER_ABERRATION -> pose.translate(side * 1.7f / 16, -.5f / 16, -2 / 16f);
            case MOLTEN_PERFORATOR, CHARGED_PERFORATOR -> pose.translate(side * 2.8f / 16, 0, 0);
            case MAGMA_WORM, OVERLOADING_WORM -> pose.translate(side * 2.6f / 16, 0, -1 / 16f);
            default -> { }
        }
        pose.scale(size, size, size);
    }

    private void orient(PoseStack pose, ItemStack stack, int side, SculkPlayer proxy, boolean gui3d) {
        boolean using = proxy.getPlayer().isUsingItem();
        var item = stack.getItem();
        UseAnim use = stack.getUseAnimation();
        if (stack.is(TensuraItemTags.FIST_WEAPONS)) {
            pose.mulPose(Axis.XP.rotationDegrees(form.floating() ? -24 : 0));
            pose.translate(0, 2 / 16f, (form.floating() ? -4 : -7) / 16f);
        } else if (item instanceof BowItem) {
            pose.mulPose(Axis.YP.rotationDegrees(-side * (using ? 8 : 48)));
            pose.mulPose(Axis.ZP.rotationDegrees(side * (form.floating() ? 18 : 61)));
            pose.mulPose(Axis.XP.rotationDegrees(using ? -10 : -20));
            pose.translate(side / 16f, 2 / 16f, -3 / 16f);
        } else if (item instanceof CrossbowItem) {
            boolean aim = using || MouthItemPlayer.charged(stack);
            pose.mulPose(Axis.YP.rotationDegrees(side * (aim ? 0 : -28)));
            pose.mulPose(Axis.XP.rotationDegrees(aim ? 0 : -20));
            pose.translate(0, .1f, -.20f);
        } else if (stack.is(TensuraItemTags.MAGIC_GRIMOIRES)) {
            pose.mulPose(Axis.XP.rotationDegrees(using ? -65 : -40));
            pose.translate(0, -3 / 16f, -3 / 16f);
        } else if (item instanceof KunaiItem) {
            pose.mulPose(Axis.YP.rotationDegrees(using ? 0 : -side * 52));
            pose.mulPose(Axis.XP.rotationDegrees(using ? -20 : 10));
        } else if (item instanceof BlockItem block && block.getBlock() instanceof TorchBlock) {
            pose.mulPose(Axis.YP.rotationDegrees(-side * 56));
            pose.mulPose(Axis.XP.rotationDegrees(-32));
            pose.scale(1.35f, 1.35f, 1.35f);
            pose.translate(0, 1 / 16f, -1 / 16f);
        } else if (item instanceof TieredItem || stack.is(Items.MACE) || stack.is(TensuraItemTags.MAGIC_STAVES)
                || stack.is(TensuraItemTags.TRIDENTS) || stack.is(Items.TRIDENT)
                || stack.is(Items.STICK) || stack.is(Items.BLAZE_ROD) || stack.is(Items.BREEZE_ROD)) {
            weapon(pose, stack, side, proxy.weaponSwing(), using);
        } else if (use == UseAnim.BOW || use == UseAnim.CROSSBOW) {
            pose.mulPose(Axis.YP.rotationDegrees(using ? 0 : -side * 28));
            pose.mulPose(Axis.XP.rotationDegrees(using ? 0 : -12));
        } else {
            boolean block = item instanceof BlockItem && gui3d;
            pose.translate(0, -.08f, block ? -.16f : -.09f);
            pose.mulPose(Axis.XP.rotationDegrees(block ? 0 : -15));
            if (!block) pose.translate(0, -.18f, -.0625f);
        }
    }

    private void shield(PoseStack pose, ItemStack stack) {
        float scale = form.height < .8f ? .58f : .72f;
        pose.scale(scale, scale, scale);
        if (stack.is(Items.SHIELD)) {
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(.5f, .5f, .65f);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.translate(0, stack.is(TensuraToolItems.ARMORSAURUS_SHIELD.get()) ? -1 / 16f : -12 / 16f, 0);
        }
    }

    private void weapon(PoseStack pose, ItemStack stack, int side, float swing, boolean using) {
        boolean claw = form.floating();
        boolean scythe = stack.is(TensuraItemTags.SCYTHES);
        boolean spear = stack.is(TensuraItemTags.SPEARS);
        boolean trident = stack.is(TensuraItemTags.TRIDENTS) || stack.is(Items.TRIDENT);
        boolean staff = stack.is(TensuraItemTags.MAGIC_STAVES);
        boolean pole = scythe || spear || trident || staff;
        boolean heavy = stack.is(TensuraItemTags.GREAT_SWORDS) || stack.is(TensuraItemTags.ODACHIS)
                || stack.is(TensuraToolItems.MEAT_CRUSHER.get()) || stack.is(TensuraToolItems.KANABO.get());

        boolean throwing = using && (spear || trident);
        float yaw = claw ? 46 + 15 * swing : 71 - 33 * swing * swing;
        float pitch = claw ? 33 + 20 * swing : (scythe ? 82 : 68) + 3 * swing;
        if (throwing) {
            yaw = claw ? 0 : 20;
            pitch = spear ? -108 : -98;
        } else if (using) {
            yaw = claw ? 14 : 38;
            pitch = staff ? 66 : 45;
        }
        pose.mulPose(Axis.YP.rotationDegrees(-side * yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));

        if (!claw && scythe) pose.mulPose(Axis.YP.rotationDegrees(180));
        if (pole || heavy) {
            float scale = claw ? .86f : .74f;
            pose.scale(scale, scale, scale);

            float shift = pole ? 7 : 2;
            if (trident) shift = stack.is(Items.TRIDENT) ? 12 : 10;
            if (claw) shift = stack.is(Items.TRIDENT) ? 5 : 0;
            pose.translate(0, (throwing ? -shift : shift) / 16, scythe ? -2 / 16f : -1 / 16f);
        } else if (!claw && !stack.is(TensuraItemTags.TACHIS) && !stack.is(TensuraItemTags.LONG_SWORDS)) {
            pose.scale(1.22f, 1.22f, 1.22f);
            pose.translate(0, 1 / 16f, 0);
        }
    }
}
