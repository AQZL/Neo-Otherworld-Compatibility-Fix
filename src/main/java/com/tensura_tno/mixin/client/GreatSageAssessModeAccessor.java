package com.tensura_tno.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.AssessMode", remap = false)
public interface GreatSageAssessModeAccessor {
    @Invoker("active")
    static boolean tensuraTno$isActive() { throw new AssertionError("Mixin not applied"); }

    @Invoker("toggle")
    static void tensuraTno$toggle() { throw new AssertionError("Mixin not applied"); }

    @Invoker("release")
    static void tensuraTno$release() { throw new AssertionError("Mixin not applied"); }
}
