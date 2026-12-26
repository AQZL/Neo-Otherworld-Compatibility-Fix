package com.tensura_tno.ability.skill;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.network.ContractLittleFoxPackets;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class ContractLittleFoxSkill extends Skill {
    public ContractLittleFoxSkill() {
        super(Skill.SkillType.INTRINSIC);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(
                TensuraTNOMod.MOD_ID, "textures/skill/contract_little_fox.png");
    }

    @Override
    public MutableComponent getColoredName() {
        MutableComponent name = super.getName();

        return name == null ? null : name.withColor(0xFFD27F);
    }

    @Override
    public double getMagiculeCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return 0.0;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof ServerPlayer player)) return;
        ContractLittleFoxPackets.onSkillPressed(player);
    }
}
