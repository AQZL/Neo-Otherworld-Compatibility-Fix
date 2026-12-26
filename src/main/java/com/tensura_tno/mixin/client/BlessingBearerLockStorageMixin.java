package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.stextras.SkillLockEligibility;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.crypticdev.stextras.storage.player.STExtrasPlayerStorage", remap = false)
public abstract class BlessingBearerLockStorageMixin {
    @Shadow public abstract boolean removeLockedSkill(ResourceLocation id);

    @Inject(method = "addLockedSkill", at = @At("HEAD"), cancellable = true)
    private void tno$rejectBlessingBearerLock(ResourceLocation id, CallbackInfoReturnable<Boolean> cir) {
        if (SkillLockEligibility.BLESSING_BEARER.equals(id)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"readNbt", "fromNet"}, at = @At("TAIL"))
    private void tno$removeLegacyBlessingBearerLock(CompoundTag data, CallbackInfo ci) {
        while (removeLockedSkill(SkillLockEligibility.BLESSING_BEARER)) {
        }
    }
}
