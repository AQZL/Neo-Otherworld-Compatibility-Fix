package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tensura_tno.client.race.RaceModelPreview;
import com.tensura_tno.client.screen.GreatSageRacePreviewState;
import io.github.manasmods.manascore.race.api.ManasRace;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.RaceCarousel", remap = false)
public abstract class GreatSageRaceModelPreviewMixin {
    @Shadow @Final private List<?> races;
    @Unique private final GreatSageRacePreviewState<ManasRace> tensuraTno$raceCards =
            new GreatSageRacePreviewState<>();

    @Inject(method = "load(Ljava/util/List;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"), require = 0)
    private void tensuraTno$clearRaceCards(List<ManasRace> pool, Player player, CallbackInfo ci) {
        tensuraTno$raceCards.clear();
    }

    @Inject(method = "load(Ljava/util/List;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("RETURN"), require = 0)
    private void tensuraTno$bindRaceCards(List<ManasRace> pool, Player player, CallbackInfo ci) {
        tensuraTno$raceCards.bind(races, pool);
    }

    @Inject(method = "open(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Ldev/dedek/greatsage/client/RaceCarousel$Info;FFFFFII)V",
            at = @At("HEAD"), require = 0)
    private void tensuraTno$selectPortraitRace(GuiGraphics graphics, Font font, @Coerce Object card,
            float cx, float cy, float width, float height, float offset, int mouseX, int mouseY,
            CallbackInfo ci, @Share("tensuraTno$portraitRace") LocalRef<ManasRace> portraitRace) {
        portraitRace.set(tensuraTno$raceCards.raceFor(card));
    }

    @WrapOperation(method = "open(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Ldev/dedek/greatsage/client/RaceCarousel$Info;FFFFFII)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V",
                    remap = true),
            remap = false, require = 0)
    private void tensuraTno$renderCandidateModel(GuiGraphics graphics, int x1, int y1, int x2, int y2,
            int scale, float yOffset, float mouseX, float mouseY, LivingEntity entity,
            Operation<Void> original,
            @Share("tensuraTno$portraitRace") LocalRef<ManasRace> portraitRace) {
        RaceModelPreview.render(entity, portraitRace.get(), x2 - x1, scale,
                () -> original.call(graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, entity));
    }
}
