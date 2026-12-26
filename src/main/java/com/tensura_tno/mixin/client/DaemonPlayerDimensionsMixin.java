package com.tensura_tno.mixin.client;

import com.tensura_tno.race.DaemonForm;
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
public abstract class DaemonPlayerDimensionsMixin {
    @Unique private boolean tno$lesserDaemon;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tno$refreshDaemonForm(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        boolean lesser = DaemonForm.updateSize(player);
        if (tno$lesserDaemon != lesser) {
            tno$lesserDaemon = lesser;
            player.refreshDimensions();
        }
    }

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void tno$daemonDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (tno$lesserDaemon) cir.setReturnValue(DaemonForm.LESSER.dimensions(pose, cir.getReturnValue()));
    }
}
