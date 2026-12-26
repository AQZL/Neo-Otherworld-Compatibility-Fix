package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Player.class, priority = 1100)
public abstract class TensuraAttackEffectsSnapshotMixin {
    @Dynamic("beforeAttack is merged into Player by Tensura's MixinPlayer")
    @ModifyExpressionValue(

            method = "@tno:attackeffects",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/world/entity/player/Player;getActiveEffects()Ljava/util/Collection;"),
            remap = false,
            require = 1,
            allow = 1
    )
    private Collection<MobEffectInstance> tensuraTno$snapshotAttackEffects(
            Collection<MobEffectInstance> effects) {
        return new ArrayList<>(effects);
    }
}
