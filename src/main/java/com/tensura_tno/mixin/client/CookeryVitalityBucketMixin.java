package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.CookeryVitalityOffspring;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bucketable.class)
public interface CookeryVitalityBucketMixin {
    @Inject(method = "saveDefaultDataToBucketTag", at = @At("RETURN"))
    private static void tensuraTno$saveOrigin(Mob mob, ItemStack bucket, CallbackInfo ci) {
        CookeryVitalityOffspring.saveToBucket(mob, bucket);
    }

    @Inject(method = "loadDefaultDataFromBucketTag", at = @At("HEAD"))
    private static void tensuraTno$loadOrigin(Mob mob, CompoundTag data, CallbackInfo ci) {
        CookeryVitalityOffspring.loadFromBucket(mob, data);
    }
}
