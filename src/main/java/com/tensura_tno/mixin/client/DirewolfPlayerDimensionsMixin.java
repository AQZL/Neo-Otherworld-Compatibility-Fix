package com.tensura_tno.mixin.client;

import com.tensura_tno.race.DirewolfForm;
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
public abstract class DirewolfPlayerDimensionsMixin {
    @Unique private boolean tno$direwolf;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tno$refreshDirewolfForm(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        boolean wolf = DirewolfForm.active(player);
        if (tno$direwolf != wolf) {
            tno$direwolf = wolf;
            player.refreshDimensions();
        }
    }

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void tno$direwolfDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (tno$direwolf) cir.setReturnValue(DirewolfForm.dimensions(pose, cir.getReturnValue()));
    }
}
