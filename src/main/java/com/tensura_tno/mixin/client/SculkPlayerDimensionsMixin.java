package com.tensura_tno.mixin.client;

import com.tensura_tno.race.SculkForm;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class SculkPlayerDimensionsMixin {
    @Unique private SculkForm tno$sculkForm;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tno$refreshSculkForm(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        SculkForm form = SculkForm.physical(player);
        if (form != tno$sculkForm) {
            tno$sculkForm = form;
            player.refreshDimensions();
        }
    }

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void tno$sculkDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (tno$sculkForm == null) return;
        var original = cir.getReturnValue();
        var dimensions = tno$sculkForm.dimensions(pose, original);
        if (dimensions != original) cir.setReturnValue(dimensions);
    }
}
