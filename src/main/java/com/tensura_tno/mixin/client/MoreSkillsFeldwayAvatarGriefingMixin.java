package com.tensura_tno.mixin.client;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.world.entity.feldway.AvatarOblivionAttack", remap = false)
public abstract class MoreSkillsFeldwayAvatarGriefingMixin {
    @Inject(method = "destroyBeamBlocks(Lnet/minecraft/server/level/ServerLevel;Lcom/github/wal_bos/moreskills/world/entity/FeldwayAwakenedEntity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DZ)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void tensuraTno$checkMobGriefing(ServerLevel level, @Coerce Entity boss,
            Vec3 start, Vec3 end, double radius, boolean finisher, CallbackInfo ci) {
        if (!EventHooks.canEntityGrief(level, boss)) {
            ci.cancel();
        }
    }
}
