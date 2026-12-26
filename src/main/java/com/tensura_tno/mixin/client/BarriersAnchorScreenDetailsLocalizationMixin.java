package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.localization.BarriersClientLocalization;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.tensurabarriers.client.anchor.BarrierAnchorScreen", remap = false)
public class BarriersAnchorScreenDetailsLocalizationMixin {
    @WrapOperation(method = "coreLabel",
            at = @At(value = "INVOKE", target = "Lcom/tensurabarriers/anchor/BarrierAnchorMenu$AnchorDesignSnapshot$CoreOption;describe()Ljava/lang/String;"),
            remap = false, require = 0)
    private String tensura_tno$localizeCoreEffects(@Coerce Object option, Operation<String> original) {
        return Arrays.stream(original.call(option).split(", "))
                .map(BarriersClientLocalization::localize)
                .collect(Collectors.joining(", "));
    }

    @WrapOperation(method = "coreName",
            at = @At(value = "INVOKE", target = "Lcom/tensurabarriers/anchor/BarrierAnchorMenu$AnchorDesignSnapshot$CoreOption;displayName(Ljava/lang/String;)Ljava/lang/String;"),
            remap = false, require = 0)
    private static String tensura_tno$localizeCoreName(String itemId, Operation<String> original) {
        return BarriersClientLocalization.localize(original.call(itemId));
    }

    @ModifyReturnValue(method = "formatDuration(J)Ljava/lang/String;",
            at = @At("RETURN"), remap = false, require = 0)
    private static String tensura_tno$localizeDuration(String original, long seconds) {
        long hours = seconds / 3600L;
        long minutes = seconds % 3600L / 60L;
        if (hours >= 24L) {
            return Component.translatable("tensura_tno.compat.tensurabarriers.ui.duration.days_hours",
                    hours / 24L, String.format(Locale.ROOT, "%02d", hours % 24L)).getString();
        }
        if (hours > 0L) {
            return Component.translatable("tensura_tno.compat.tensurabarriers.ui.duration.hours_minutes",
                    hours, String.format(Locale.ROOT, "%02d", minutes)).getString();
        }
        if (minutes > 0L) {
            return Component.translatable("tensura_tno.compat.tensurabarriers.ui.duration.minutes_seconds",
                    minutes, String.format(Locale.ROOT, "%02d", seconds % 60L)).getString();
        }
        return Component.translatable("tensura_tno.compat.tensurabarriers.ui.duration.seconds", seconds).getString();
    }

    @ModifyReturnValue(method = "formatTicks(I)Ljava/lang/String;",
            at = @At("RETURN"), remap = false, require = 0)
    private static String tensura_tno$localizeBuildSeconds(String original) {
        return original.endsWith("s")
                ? Component.translatable("tensura_tno.compat.tensurabarriers.ui.duration.seconds",
                        original.substring(0, original.length() - 1)).getString()
                : original;
    }
}
