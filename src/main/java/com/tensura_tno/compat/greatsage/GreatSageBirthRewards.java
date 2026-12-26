package com.tensura_tno.compat.greatsage;

import dev.dedek.greatsage.ReincarnationPool;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class GreatSageBirthRewards {
    private static final ThreadLocal<Boolean> RANDOM_BIRTH = ThreadLocal.withInitial(() -> false);

    private GreatSageBirthRewards() {}

    public static boolean allowed(ServerPlayer player, ManasSkill candidate) {
        if (!(candidate instanceof Skill skill)) return false;
        ResourceLocation id = SkillAPI.getSkillRegistry().getId(skill);
        if (id == null || ReincarnationPool.excluded(id.toString())) return false;
        if (!skill.canLearnSkill(skill.createDefaultInstance(), player)) return false;

        boolean unique = skill.getType() == Skill.SkillType.UNIQUE
                || skill.getType() == Skill.SkillType.ULTIMATE;
        if (unique) {
            if (player.level().getGameRules().getBoolean(TensuraGameRules.NO_UNIQUE_START)) return false;
            if (player.level().getGameRules().getBoolean(TensuraGameRules.TRULY_UNIQUE)
                    && TensuraStorages.getUniqueStorageFrom(player.server.overworld()).hasSkill(id)) return false;
        }

        boolean normalBirth = skill.getType() == Skill.SkillType.UNIQUE
                && (ReincarnationMenu.CONFIG.Skills.startingSkills.contains(id.toString())
                    || ReincarnationMenu.CONFIG.Skills.secondSkills.contains(id.toString()))
                && GreatSageBirthRequirements.inheritsDefaultAcquisition(
                        skill.getClass(), TensuraSkill.class, Player.class);
        boolean basicResistance = skill.getType() == Skill.SkillType.RESISTANCE
                && (!(skill instanceof ResistSkill resistance)
                    || resistance.getResistType() == ResistSkill.ResistType.RESISTANCE)
                && ReincarnationMenu.CONFIG.Skills.learnableResistances.contains(id.toString());

        boolean basicBirthIntrinsic = skill.getType() == Skill.SkillType.INTRINSIC
                && id.getNamespace().equals("tensura") && id.getPath().equals("water_breathing");
        return normalBirth || basicResistance || basicBirthIntrinsic
                || skill.checkAcquiringRequirement(player, EnergyHelper.getMaxEP(player));
    }

    public static void recordUnique(ServerPlayer player, ManasSkill candidate) {
        if (candidate instanceof Skill skill
                && (skill.getType() == Skill.SkillType.UNIQUE || skill.getType() == Skill.SkillType.ULTIMATE)) {
            ResourceLocation id = SkillAPI.getSkillRegistry().getId(skill);
            if (id != null) {
                var unique = TensuraStorages.getUniqueStorageFrom(player.server.overworld());
                unique.addSkill(id, player.getUUID());
                unique.markDirty();
            }
        }
    }

    public static boolean randomBirthActive() {
        return RANDOM_BIRTH.get();
    }

    public static void withRandomBirth(Runnable action) {
        boolean previous = RANDOM_BIRTH.get();
        RANDOM_BIRTH.set(true);
        try {
            action.run();
        } finally {
            if (previous) RANDOM_BIRTH.set(true);
            else RANDOM_BIRTH.remove();
        }
    }
}
