package com.tensura_tno.mixin.client;

import com.tensura_tno.race.InsectForm;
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
public abstract class InsectPlayerDimensionsMixin {
    @Unique private InsectForm tno$insectForm = InsectForm.NONE;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tno$refreshInsectForm(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        InsectForm form = InsectForm.updateSize(player);
        if (form != tno$insectForm) {
            tno$insectForm = form;
            player.refreshDimensions();
        }
    }

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void tno$insectDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (tno$insectForm == null || tno$insectForm == InsectForm.NONE) return;
        var original = cir.getReturnValue();
        var dimensions = tno$insectForm.dimensions(pose, original);
        if (dimensions != original) cir.setReturnValue(dimensions);
    }
}
