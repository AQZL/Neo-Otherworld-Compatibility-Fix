package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.localization.GreatSageUiLocalization;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.RaceCarousel", remap = false)
public class GreatSageRaceLocalizationMixin {
    @WrapOperation(
            method = "describe(Lio/github/manasmods/manascore/race/api/ManasRace;Lnet/minecraft/world/entity/player/Player;)Ldev/dedek/greatsage/client/RaceCarousel$Info;",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 0, remap = true),
            remap = false, require = 0)
    private static MutableComponent tensura_tno$localizeAlignment(String text, Operation<MutableComponent> original) {
        MutableComponent translated = GreatSageUiLocalization.createComponent(text);
        return translated != null ? translated : original.call(text);
    }
}
