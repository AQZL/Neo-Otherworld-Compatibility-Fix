package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.iaf.IceAndFireBreathCompat;
import io.github.manasmods.tensura.entity.magic.breath.IceBreathProjectile;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IceBreathProjectile.class)
public abstract class IceAndFireIceBreathCompatMixin {
    @Inject(method = "applyBlockInteraction(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true)
    private void tno$chargeIceForge(Vec3 pos, BlockPos blockPos, BlockState state, CallbackInfo ci) {
        if (!IceAndFireBreathCompat.isBlock(state, "dragonforge_ice_input")) return;
        IceBreathProjectile breath = (IceBreathProjectile) (Object) this;
        BlockEntity forge = breath.level().getBlockEntity(blockPos);
        if (!IceAndFireBreathCompat.isForgeInput(forge)) return;
        if ((float) breath.level().getRandom().nextInt(0, 32) < breath.getDamage()) {
            IceAndFireBreathCompat.chargeForge(forge);
        }
        ci.cancel();
    }

    @Inject(method = "applyBlockInteraction(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("TAIL"))
    private void tno$placeIceSpikes(Vec3 pos, BlockPos blockPos, BlockState state, CallbackInfo ci) {
        IceBreathProjectile breath = (IceBreathProjectile) (Object) this;
        Block spikes = IceAndFireBreathCompat.block("dragon_ice_spikes");
        if (spikes == null || !breath.level().getBlockState(blockPos.above()).isAir()
                || !spikes.defaultBlockState().canSurvive(breath.level(), blockPos.above())
                || TensuraSkillEvents.SKILL_GRIEF_PRE.invoker()
                .grief(breath.getSkill(), breath.level(), breath.getOwner(), pos.x(), pos.y() + 1.0D, pos.z()).isFalse()) {
            return;
        }
        breath.level().setBlockAndUpdate(blockPos.above(), spikes.defaultBlockState());
        TensuraSkillEvents.SKILL_GRIEF_POS.invoker()
                .grief(breath.getSkill(), breath.level(), breath.getOwner(), pos.x(), pos.y() + 1.0D, pos.z());
    }
}
