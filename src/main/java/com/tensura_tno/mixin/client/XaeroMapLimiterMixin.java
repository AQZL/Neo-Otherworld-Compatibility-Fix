package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.IntBuffer;
import org.lwjgl.opengl.ATIMeminfo;
import org.lwjgl.opengl.NVXGPUMemoryInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "xaero.map.MapLimiter", remap = false)
public class XaeroMapLimiterMixin {
    @Unique private IntBuffer tensuraTno$lastVramBuffer;
    @Unique private int tensuraTno$lastQuery;
    @Unique private long tensuraTno$sampleTime;

    @WrapOperation(method = "updateAvailableVRAM()V", remap = false, require = 0, at = @At(
            value = "INVOKE", remap = false,
            target = "Lorg/lwjgl/opengl/GL11;glGetIntegerv(ILjava/nio/IntBuffer;)V"))
    private void tensuraTno$sampleVram(int query, IntBuffer buffer, Operation<Void> original) {
        tensuraTno$pollIfNeeded(query, buffer, original, System.nanoTime());
    }

    @Unique
    private void tensuraTno$pollIfNeeded(int query, IntBuffer buffer, Operation<Void> original, long now) {
        if ((query != NVXGPUMemoryInfo.GL_GPU_MEMORY_INFO_CURRENT_AVAILABLE_VIDMEM_NVX
                && query != ATIMeminfo.GL_TEXTURE_FREE_MEMORY_ATI) || buffer.position() != 0 || !buffer.hasRemaining()) {
            tensuraTno$lastVramBuffer = null;
            original.call(query, buffer);
            return;
        }

        if (buffer == tensuraTno$lastVramBuffer && query == tensuraTno$lastQuery
                && buffer.get(0) >= 512 * 1024 && now - tensuraTno$sampleTime < 50_000_000L) {
            return;
        }
        original.call(query, buffer);
        tensuraTno$lastQuery = query;
        tensuraTno$lastVramBuffer = buffer;
        tensuraTno$sampleTime = now;
    }
}
