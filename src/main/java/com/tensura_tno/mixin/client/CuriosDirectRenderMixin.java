package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.race.RaceCurioVisibility;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "artifacts.neoforge.integration.curios.CuriosRenderingHandler",
        "de.ellpeck.naturesaura.renderers.PlayerLayerTrinkets"
}, remap = false)
abstract class CuriosDirectRenderMixin {
    @WrapOperation(method = {
            "renderArm(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/world/entity/HumanoidArm;)V",
            "render(Lnet/minecraft/world/entity/player/Player;Lde/ellpeck/naturesaura/api/render/ITrinketItem$RenderType;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
    },
            at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/api/CuriosApi;getCuriosInventory(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"),
            require = 0, remap = false)
    private Optional<?> tensuraTno$visibleCurios(LivingEntity entity, Operation<Optional<?>> original) {
        return RaceCurioVisibility.shouldHide(entity) ? Optional.empty() : original.call(entity);
    }
}
