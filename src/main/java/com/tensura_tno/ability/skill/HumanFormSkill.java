package com.tensura_tno.ability.skill;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.race.SlimeHumanFormState;
import com.tensura_tno.race.SlimeRaceHelper;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public class HumanFormSkill extends Skill {
    public static final ResourceLocation HUMAN_FORM_SCALE =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "human_form_scale");

    public static final ResourceLocation HUMAN_FORM_SPEED =
            ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "human_form_speed");

    private static final double SPEED_COMPENSATION = 0.03D;

    private static final ResourceLocation TENSURA_WIDTH_MULTIPLIER_ID =
            ResourceLocation.fromNamespaceAndPath("tensura", "width_multiplier");
    private static final ResourceLocation TENSURA_HEIGHT_MULTIPLIER_ID =
            ResourceLocation.fromNamespaceAndPath("tensura", "height_multiplier");

    private static final double TARGET_VALUE = 1.0D;

    public static final double MAGICULE_COST = 1000.0D;

    public HumanFormSkill() {
        super(Skill.SkillType.INTRINSIC);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(
                TensuraTNOMod.MOD_ID, "textures/skill/human_form.png");
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 2;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return mode == 1 ? "human_form.release" : super.getModeId(instance, mode);
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return mode == 0 ? 1 : 0;
    }

    @Override
    public boolean checkAcquiringRequirement(Player entity, double newEP) {
        IExistence existence = TensuraStorages.getExistenceFrom(entity);
        return existence.isTrueDemonLord() || existence.isTrueHero();
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return false;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return false;
    }

    @Override
    public double getMagiculeCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return mode == 0 ? MAGICULE_COST : 0.0D;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (entity.level().isClientSide()) return;
        if (mode == 1) {
            setHumanForm(entity, false);
            return;
        }
        if (mode != 0) return;
        if (EnergyHelper.isOutOfEnergy(entity, instance, mode)) return;
        setHumanForm(entity, true);
    }

    private static void setHumanForm(LivingEntity entity, boolean enabled) {
        if (entity instanceof ServerPlayer player && SlimeHumanFormState.isUnlocked(player)
                && SlimeRaceHelper.isSlimeRace(player)) {
            SlimeHumanFormState.setChecked(player, enabled);
        } else if (enabled) {
            applyHumanForm(entity);
        } else {
            removeHumanForm(entity);
        }
    }

    public static void applyHumanForm(LivingEntity entity) {
        boolean changed = lockToOne(entity, entity.getAttribute(Attributes.SCALE));
        changed |= lockToOne(entity, getAttribute(entity, TENSURA_WIDTH_MULTIPLIER_ID));
        changed |= lockToOne(entity, getAttribute(entity, TENSURA_HEIGHT_MULTIPLIER_ID));
        applySpeedCompensation(entity);
        if (changed) {
            entity.refreshDimensions();
        }
    }

    public static void removeHumanForm(LivingEntity entity) {
        boolean removed = removeOurModifier(entity.getAttribute(Attributes.SCALE));
        removed |= removeOurModifier(getAttribute(entity, TENSURA_WIDTH_MULTIPLIER_ID));
        removed |= removeOurModifier(getAttribute(entity, TENSURA_HEIGHT_MULTIPLIER_ID));
        removeSpeedCompensation(entity);
        if (removed) {
            entity.refreshDimensions();
        }
    }

    private static void applySpeedCompensation(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(HUMAN_FORM_SPEED);
        speed.addOrReplacePermanentModifier(
                new AttributeModifier(HUMAN_FORM_SPEED, SPEED_COMPENSATION,
                        AttributeModifier.Operation.ADD_VALUE));
    }

    private static void removeSpeedCompensation(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        if (speed.getModifier(HUMAN_FORM_SPEED) == null) return;
        speed.removeModifier(HUMAN_FORM_SPEED);
    }

    private static boolean lockToOne(LivingEntity entity, AttributeInstance instance) {
        if (instance == null) return false;
        instance.removeModifier(HUMAN_FORM_SCALE);
        double delta = TARGET_VALUE - instance.getValue();
        instance.addOrReplacePermanentModifier(
                new AttributeModifier(HUMAN_FORM_SCALE, delta, AttributeModifier.Operation.ADD_VALUE));
        return true;
    }

    private static boolean removeOurModifier(AttributeInstance instance) {
        if (instance == null) return false;
        if (instance.getModifier(HUMAN_FORM_SCALE) == null) return false;
        instance.removeModifier(HUMAN_FORM_SCALE);
        return true;
    }

    private static AttributeInstance getAttribute(LivingEntity entity, ResourceLocation id) {
        Attribute raw = BuiltInRegistries.ATTRIBUTE.get(id);
        if (raw == null) return null;
        Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(raw);
        return entity.getAttribute(holder);
    }
}
