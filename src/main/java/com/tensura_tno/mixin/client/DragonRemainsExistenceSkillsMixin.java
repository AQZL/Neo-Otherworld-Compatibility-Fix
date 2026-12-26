package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.iaf.DragonRemainsSkills;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.data.existence.EntityExistenceData;
import io.github.manasmods.tensura.handler.AttributeHandler;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AttributeHandler.class, remap = false)
public abstract class DragonRemainsExistenceSkillsMixin {
    @Inject(method = "initEntityExistence",
            at = @At(value = "INVOKE",
                    target = "Lio/github/manasmods/tensura/data/existence/EntityExistenceData;abilities()Ljava/util/Optional;",
                    ordinal = 0), cancellable = true, require = 1)
    private static void tensuraTno$skipRemainsInitialSkills(LivingEntity entity, LevelAccessor level,
            IExistence existence, EntityExistenceData data, CallbackInfo ci) {
        if (!DragonRemainsSkills.shouldBlock(entity)) {
            return;
        }

        DragonRemainsSkills.clearIfRemains(SkillAPI.getSkillsFrom(entity));
        existence.setSkippingEPDrop(false);
        existence.markDirty();
        ci.cancel();
    }
}
