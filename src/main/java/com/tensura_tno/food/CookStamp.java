package com.tensura_tno.food;

import java.util.concurrent.ThreadLocalRandom;

import com.tensura_tno.world.TensuraTNOGameRules;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class CookStamp {
    private static final String TAG_KEY = "tno_cook_stamp";
    private static final String TAG_BONUS = "bonus";
    private static final String TAG_STAMPED = "stamped";
    private static final String TAG_EFFECT_SCALE = "effect_scale";
    private static final ResourceLocation COOK_SKILL_ID =
            ResourceLocation.fromNamespaceAndPath("tensura", "cook");

    private CookStamp() {}

    private static CompoundTag getCustomNbt(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.copyTag() : new CompoundTag();
    }

    private static void setCustomNbt(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static void stripStamp(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        CompoundTag tag = data.copyTag();
        if (!tag.contains(TAG_KEY)) return;
        tag.remove(TAG_KEY);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    public static boolean isStamped(ItemStack stack) {
        CompoundTag root = getCustomNbt(stack);
        return root.contains(TAG_KEY) && root.getCompound(TAG_KEY).getBoolean(TAG_STAMPED);
    }

    public static double getBonus(ItemStack stack) {
        CompoundTag root = getCustomNbt(stack);
        if (!root.contains(TAG_KEY)) return 0;
        CompoundTag stamp = root.getCompound(TAG_KEY);
        if (!stamp.getBoolean(TAG_STAMPED)) return 0;
        return stamp.getDouble(TAG_BONUS);
    }

    public static double getEffectScale(ItemStack stack) {
        CompoundTag root = getCustomNbt(stack);
        if (!root.contains(TAG_KEY)) return 0;
        CompoundTag stamp = root.getCompound(TAG_KEY);
        if (!stamp.getBoolean(TAG_STAMPED)) return 0;
        return stamp.contains(TAG_EFFECT_SCALE) ? stamp.getDouble(TAG_EFFECT_SCALE) : 1.0;
    }

    public static void tryStamp(ItemStack stack, Player player) {
        if (stack.isEmpty()) return;

        if (!TensuraTNOGameRules.isCookFoodEpEnabled(player.level())) return;
        var food = stack.getFoodProperties(player);
        if (food == null) return;

        if (food.nutrition() <= 0 && food.saturation() <= 0.0F) {
            stripStamp(stack);
            return;
        }
        if (normalizeStamp(stack)) return;

        double mastery = getCookMastery(player);
        if (mastery < 0) return;

        double multiplier = rollMultiplier(mastery);

        stamp(stack, multiplier, 1.0);
    }

    public static void tryStampScaled(ItemStack stack, LivingEntity entity, double effectScale) {
        if (stack.isEmpty()) return;
        if (!TensuraTNOGameRules.isCookFoodEpEnabled(entity.level())) return;
        var food = stack.getFoodProperties(entity);
        if (food == null) return;
        if (food.nutrition() <= 0 && food.saturation() <= 0.0F) {
            stripStamp(stack);
            return;
        }
        if (normalizeStamp(stack)) return;

        double multiplier = 1.0;
        if (entity instanceof Player player) {
            double mastery = getCookMastery(player);
            if (mastery >= 0) {
                multiplier = rollMultiplier(mastery);
            }
        }

        stamp(stack, multiplier, effectScale);
    }

    public static void tryStampScaledWithStoveBonus(ItemStack stack, LivingEntity entity, double effectScale) {
        if (stack.isEmpty()) return;
        if (!TensuraTNOGameRules.isCookFoodEpEnabled(entity.level())) return;
        var food = stack.getFoodProperties(entity);
        if (food == null) return;
        if (food.nutrition() <= 0 && food.saturation() <= 0.0F) {
            stripStamp(stack);
            return;
        }
        if (normalizeStamp(stack)) return;

        double multiplier = 1.0;
        if (entity instanceof Player player) {
            double mastery = getCookMastery(player);
            if (mastery >= 0) {
                multiplier = rollMultiplier(mastery);

                multiplier += ThreadLocalRandom.current().nextDouble(0.01, 0.0501);
            }
        }

        stamp(stack, multiplier, effectScale);
    }

    private static void stamp(ItemStack stack, double multiplier, double effectScale) {
        CompoundTag root = getCustomNbt(stack);
        CompoundTag stamp = new CompoundTag();
        stamp.putBoolean(TAG_STAMPED, true);
        stamp.putDouble(TAG_BONUS, normalizeMultiplier(multiplier));
        stamp.putDouble(TAG_EFFECT_SCALE, effectScale);
        root.put(TAG_KEY, stamp);
        setCustomNbt(stack, root);
    }

    private static double normalizeMultiplier(double multiplier) {
        int bonusPct = (int) Math.round((multiplier - 1.0) * 100.0);
        return 1.0 + bonusPct / 100.0;
    }

    private static boolean normalizeStamp(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;

        CompoundTag root = data.copyTag();
        if (!root.contains(TAG_KEY)) return false;

        CompoundTag stamp = root.getCompound(TAG_KEY);
        if (!stamp.getBoolean(TAG_STAMPED)) return false;

        if (stamp.contains(TAG_BONUS)) {
            double oldBonus = stamp.getDouble(TAG_BONUS);
            double normalizedBonus = normalizeMultiplier(oldBonus);
            if (Double.compare(oldBonus, normalizedBonus) != 0) {
                stamp.putDouble(TAG_BONUS, normalizedBonus);
                root.put(TAG_KEY, stamp);
                setCustomNbt(stack, root);
            }
        }

        return true;
    }

    public static double getCookMastery(Player player) {
        Skills skills = SkillAPI.getSkillsFrom(player);
        for (var inst : skills.getLearnedSkills()) {
            ResourceLocation id = inst.getSkillId();
            if (COOK_SKILL_ID.equals(id)) {
                return inst.getMastery();
            }
        }
        return -1;
    }

    private static double rollMultiplier(double mastery) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (mastery >= 100) {
            return 1.0 + rng.nextDouble(0.01, 0.021);
        } else if (mastery >= 50) {
            return 1.0;
        } else if (mastery >= 10) {
            return 1.0 + rng.nextDouble(-0.05, -0.019);
        } else {
            return 1.0 + rng.nextDouble(-0.15, -0.059);
        }
    }
}
