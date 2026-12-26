package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tensura_tno.client.compat.CosmicEntropyIdlePass;
import java.lang.invoke.MethodHandles;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.github.wal_bos.cosmicentropy.platform.neoforge.ClientHooks", remap = false)
public abstract class CosmicEntropyIdleLogoMixin {
    @Unique
    private static final CosmicEntropyIdlePass tensuraTno$pass = new CosmicEntropyIdlePass(MethodHandles.lookup());

    @ModifyExpressionValue(method = "pipeline(Lcom/github/wal_bos/cosmicentropy/api/render/RenderStage;)Lcom/github/wal_bos/cosmicentropy/client/pipeline/PipelineEngine;",
            at = @At(value = "INVOKE", target = "Lcom/github/wal_bos/cosmicentropy/api/render/CosmicRender;hasFeatures(Lcom/github/wal_bos/cosmicentropy/api/render/RenderStage;Lcom/github/wal_bos/cosmicentropy/api/render/Compatibility$Snapshot;)Z"),
            require = 0, remap = false)
    private static boolean tensuraTno$needsPipeline(boolean registered, @Coerce Object stage) {
        if (!registered || !(stage instanceof Enum<?> value) || !"FINAL".equals(value.name())
                || !RenderSystem.isOnRenderThread() || !tensuraTno$pass.canSkip()) return registered;

        GL11C.glFlush();
        return false;
    }
}
