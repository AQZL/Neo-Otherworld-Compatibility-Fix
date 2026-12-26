package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.iaf.IceAndFireBreathCompat;
import io.github.manasmods.tensura.entity.magic.breath.FlameBreathProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlameBreathProjectile.class)
public abstract class IceAndFireFlameBreathCompatMixin {
    @Inject(method = "applyBlockInteraction(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true)
    private void tno$chargeFireForge(Vec3 pos, BlockPos blockPos, BlockState state, CallbackInfo ci) {
        if (!IceAndFireBreathCompat.isBlock(state, "dragonforge_fire_input")) return;
        FlameBreathProjectile breath = (FlameBreathProjectile) (Object) this;
        BlockEntity forge = breath.level().getBlockEntity(blockPos);
        if (!IceAndFireBreathCompat.isForgeInput(forge)) return;
        if ((float) breath.level().getRandom().nextInt(0, 32) < breath.getDamage()) {
            IceAndFireBreathCompat.chargeForge(forge);
        }
        ci.cancel();
    }
}
