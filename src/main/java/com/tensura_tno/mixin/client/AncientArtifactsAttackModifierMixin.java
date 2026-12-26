package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tensura_tno.compat.ancientartifacts.AncientArtifactsAttackGuard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Player.class)
public abstract class AncientArtifactsAttackModifierMixin {
    @WrapMethod(method = "attack(Lnet/minecraft/world/entity/Entity;)V", require = 1)
    private void tensuraTno$scopeAncientArtifactModifier(Entity target, Operation<Void> original) {
        AncientArtifactsAttackGuard.attack((Player) (Object) this, () -> original.call(target));
    }
}
