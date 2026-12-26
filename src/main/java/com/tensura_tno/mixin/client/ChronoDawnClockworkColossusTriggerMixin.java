package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tensura_tno.compat.chronodawn.ChronoDawnEngineRooms;
import com.tensura_tno.compat.chronodawn.ChronoDawnSpawn;
import com.tensura_tno.compat.chronodawn.ChronoDawnSpawn.ColossusPass;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.chronodawn.worldgen.spawning.ClockworkColossusSpawner", remap = false)
public abstract class ChronoDawnClockworkColossusTriggerMixin {
    @Shadow @Final private static ResourceLocation CLOCKWORK_DEPTHS_ID;
    @Shadow @Final private static Map<ResourceLocation, Set<BoundingBox>> engineRooms;
    @Shadow public static void registerEngineRoom(ServerLevel level, BoundingBox room) { throw new AssertionError(); }

    @Inject(method = "checkAndSpawnColossus", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lcom/chronodawn/worldgen/spawning/ClockworkColossusSpawner;engineRooms:Ljava/util/Map;"))
    private static void tensuraTno$recoverMissingRoom(ServerLevel level, CallbackInfo ci) {
        Structure depths = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(CLOCKWORK_DEPTHS_ID);
        if (depths == null) return;
        for (var player : level.players()) {
            BoundingBox room = ChronoDawnEngineRooms.findRoom(level, depths, player.blockPosition());
            if (room == null) continue;
            Set<BoundingBox> known = engineRooms.get(level.dimension().location());
            if (known == null || !known.contains(room)) registerEngineRoom(level, room);
        }
    }

    @ModifyExpressionValue(method = "findEngineRoomMarkersInBoundingBox", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;betweenClosed(IIIIII)Ljava/lang/Iterable;"))
    private static Iterable<BlockPos> tensuraTno$onlyBlockEntities(Iterable<BlockPos> volume,
            ServerLevel level, BoundingBox room) {
        return ChronoDawnEngineRooms.markerCandidates(level, room);
    }

    @WrapOperation(method = "checkAndSpawnColossus", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/data/BossSpawnData;hasClockworkColossusStructureSpawned(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean tensuraTno$skipRepeatedRoom(@Coerce Object data, BlockPos center, Operation<Boolean> hasSpawned,
            @Share("colossusPass") LocalRef<ColossusPass> pass) {
        return (pass.get() != null && pass.get().attempted(center)) || hasSpawned.call(data, center);
    }

    @WrapOperation(method = "checkAndSpawnColossus", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/data/BossSpawnData;markClockworkColossusStructureSpawned(Lnet/minecraft/core/BlockPos;)V"))
    private static void tensuraTno$deferColossusMark(@Coerce Object data, BlockPos center, Operation<Void> mark,
            @Share("colossusPass") LocalRef<ColossusPass> pass) {
        if (pass.get() == null) pass.set(new ColossusPass());
        pass.get().defer(center, () -> mark.call(data, center));
    }

    @WrapOperation(method = "checkAndSpawnColossus", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/worldgen/spawning/ClockworkColossusSpawner;spawnClockworkColossusAtEngineRoom(Lnet/minecraft/server/level/ServerLevel;Ljava/util/List;)V"))
    private static void tensuraTno$attemptColossus(ServerLevel level, List<BlockPos> markers, Operation<Void> spawn,
            @Share("colossusPass") LocalRef<ColossusPass> pass) {
        if (pass.get() == null) spawn.call(level, markers);
        else pass.get().spawn(() -> spawn.call(level, markers));
    }

    @ModifyExpressionValue(method = "spawnClockworkColossusAtEngineRoom", at = @At(value = "INVOKE",
            target = "Lcom/chronodawn/worldgen/spawning/ClockworkColossusSpawner;isColossusNearby(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean tensuraTno$preserveExistingColossus(boolean present) {
        return ChronoDawnSpawn.observe(present);
    }

    @ModifyExpressionValue(method = "spawnClockworkColossusAtEngineRoom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tensuraTno$observeColossus(boolean added, @Cancellable CallbackInfo ci) {
        if (!added) ci.cancel();
        return ChronoDawnSpawn.observe(added);
    }
}
