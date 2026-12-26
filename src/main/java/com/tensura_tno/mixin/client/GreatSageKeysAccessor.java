package com.tensura_tno.mixin.client;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.GreatSageKeys", remap = false)
public interface GreatSageKeysAccessor {
    @Accessor("ASSESS")
    static KeyMapping tensuraTno$assessmentKey() { throw new AssertionError("Mixin not applied"); }
}
