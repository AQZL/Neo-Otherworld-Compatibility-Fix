package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.iaf.IceAndFireBreathCompat;
import io.github.manasmods.tensura.entity.magic.breath.ThunderBreathProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThunderBreathProjectile.class)
public abstract class IceAndFireThunderBreathCompatMixin {
    @Inject(method = "applyBlockInteraction(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true)
    private void tno$chargeLightningForge(Vec3 pos, BlockPos blockPos, BlockState state, CallbackInfo ci) {
        if (!IceAndFireBreathCompat.isBlock(state, "dragonforge_lightning_input")) return;
        ThunderBreathProjectile breath = (ThunderBreathProjectile) (Object) this;
        BlockEntity forge = breath.level().getBlockEntity(blockPos);
        if (!IceAndFireBreathCompat.isForgeInput(forge)) return;
        if ((float) breath.level().getRandom().nextInt(0, 32) < breath.getDamage()) {
            IceAndFireBreathCompat.chargeForge(forge);
        }
        ci.cancel();
    }
}
