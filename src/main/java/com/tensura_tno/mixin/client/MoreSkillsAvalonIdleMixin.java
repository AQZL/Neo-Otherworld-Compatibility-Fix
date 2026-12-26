package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.client.fx.ArthurAvalonVfxChannel", remap = false)
public abstract class MoreSkillsAvalonIdleMixin {
    @Unique private static final VarHandle tensuraTno$casts = tensuraTno$findCasts();

    @Unique
    private static VarHandle tensuraTno$findCasts() {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            return lookup.findVarHandle(lookup.lookupClass(), "casts", List.class);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    @WrapOperation(method = "render(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V",
            at = @At(value = "INVOKE", target = "Lcom/github/wal_bos/moreskills/client/fx/ClientVfxGate;allowed(Ljava/lang/String;)Z"),
            require = 0, remap = false)
    private boolean tensuraTno$hasWork(String id, Operation<Boolean> original) {
        if (tensuraTno$casts != null && tensuraTno$casts.get((Object) this) instanceof List<?> casts && casts.isEmpty()) {
            return false;
        }
        return original.call(id);
    }
}
