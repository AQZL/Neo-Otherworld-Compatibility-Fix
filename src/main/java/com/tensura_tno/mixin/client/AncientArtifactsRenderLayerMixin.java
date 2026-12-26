package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tensura_tno.client.race.RaceCurioVisibility;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = {
        "org.crypticdev.ancient_artifacts.client.AmuletLayer",
        "org.crypticdev.ancient_artifacts.client.BeltLayer",
        "org.crypticdev.ancient_artifacts.client.BootsLayer",
        "org.crypticdev.ancient_artifacts.client.BraceletsLayer",
        "org.crypticdev.ancient_artifacts.client.ChestEmblemLayer",
        "org.crypticdev.ancient_artifacts.client.FinLayer",
        "org.crypticdev.ancient_artifacts.client.HornsLayer",
        "org.crypticdev.ancient_artifacts.client.PendantLayer",
        "org.crypticdev.ancient_artifacts.client.TasselsLayer"
}, remap = false)
public abstract class AncientArtifactsRenderLayerMixin {
    @Unique private WeakReference<LivingEntity> tensuraTno$wearer;
    @Unique private Object tensuraTno$artifact;
    @Unique private long tensuraTno$gameTime;
    @Unique private int tensuraTno$playerTick;
    @Unique private boolean tensuraTno$equipped;

    @WrapOperation(method = "render",
            at = @At(value = "INVOKE", target = "Lorg/crypticdev/ancient_artifacts/platform/PlatformEquipment;hasArtifact(Lnet/minecraft/world/entity/LivingEntity;Lorg/crypticdev/ancient_artifacts/artifact/ArtifactDefinition;)Z"),
            require = 0, remap = false)
    private boolean tensuraTno$checkLayer(LivingEntity entity, @Coerce Object artifact, Operation<Boolean> original) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) return original.call(entity, artifact);
        boolean equipped = entity == mc.player && mc.screen == null
                ? tensuraTno$cachedEquipment(entity, artifact, original)
                : original.call(entity, artifact);

        return equipped && !RaceCurioVisibility.shouldHide(entity);
    }

    @Unique
    private boolean tensuraTno$cachedEquipment(LivingEntity entity, Object artifact, Operation<Boolean> original) {
        long time = entity.level().getGameTime();
        boolean samePlayer = tensuraTno$wearer != null && tensuraTno$wearer.refersTo(entity);
        if (!samePlayer || tensuraTno$artifact != artifact || tensuraTno$gameTime != time
                || tensuraTno$playerTick != entity.tickCount) {
            tensuraTno$equipped = original.call(entity, artifact);
            if (!samePlayer) tensuraTno$wearer = new WeakReference<>(entity);
            tensuraTno$artifact = artifact;
            tensuraTno$gameTime = time;
            tensuraTno$playerTick = entity.tickCount;
        }
        return tensuraTno$equipped;
    }
}
