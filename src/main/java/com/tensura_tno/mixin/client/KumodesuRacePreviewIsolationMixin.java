package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.client.race.RaceModelPreview;
import com.tensura_tno.compat.KumodesuRacePreviewGuard;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.Races;
import io.github.manasmods.manascore.race.impl.RaceStorage;
import io.github.manasmods.manascore.storage.api.StorageHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = RaceAPI.class, priority = 500, remap = false)
public abstract class KumodesuRacePreviewIsolationMixin {
    @WrapMethod(method = "getRaceFrom(Lnet/minecraft/world/entity/LivingEntity;)Lio/github/manasmods/manascore/race/api/Races;")
    private static Races tensuraTno$isolateRacePreview(LivingEntity entity, Operation<Races> original) {
        Races modelPreview = RaceModelPreview.current(entity);
        if (modelPreview != null) return modelPreview;
        Races candidate = original.call(entity);
        boolean clientSide = entity.level().isClientSide();
        Minecraft client = clientSide ? Minecraft.getInstance() : null;
        boolean clientThread = client != null && client.isSameThread();
        return KumodesuRacePreviewGuard.filter(candidate, clientSide, clientThread,
                clientThread && entity == client.player,
                () -> ((StorageHolder) entity).manasCore$getStorage(RaceStorage.getKey()));
    }
}
