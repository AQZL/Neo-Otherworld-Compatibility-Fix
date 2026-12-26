package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tensura_tno.client.compat.MoreSkillsPathsPortalScanScheduler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.client.fx.PathsPortalStrandRenderer", remap = false)
public abstract class MoreSkillsPathsPortalStrandPerformanceMixin {
    @Unique
    private static final String TENSURA_TNO$TICK_STRANDS =
            "tickStrands(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;)V";
    @Unique
    private static final MoreSkillsPathsPortalScanScheduler tensuraTno$portalScan =
            new MoreSkillsPathsPortalScanScheduler();
    @Unique
    private static boolean tensuraTno$scanRedirectActive;

    @ModifyExpressionValue(
            method = TENSURA_TNO$TICK_STRANDS,
            at = @At(
                    value = "FIELD", opcode = Opcodes.GETSTATIC, ordinal = 0,
                    target = "Lcom/github/wal_bos/moreskills/client/fx/PathsPortalStrandRenderer;scanCooldown:I",
                    remap = false
            ),
            remap = false,
            require = 0
    )
    private static int tensuraTno$scanEveryFrame(int originalCooldown) {
        return tensuraTno$scanRedirectActive ? 0 : originalCooldown;
    }

    @Redirect(
            method = TENSURA_TNO$TICK_STRANDS,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;",
                    remap = true
            ),
            remap = false,
            require = 0
    )
    private static Iterable<BlockPos> tensuraTno$scanPortalBlocksIncrementally(
            BlockPos lower, BlockPos upper, ClientLevel level, Vec3 camera
    ) {
        if (level == null || !MoreSkillsPathsPortalScanScheduler.matchesSearchBox(lower, upper)) {
            tensuraTno$scanRedirectActive = false;
            tensuraTno$portalScan.reset();
            return level == null ? java.util.List.of() : BlockPos.betweenClosed(lower, upper);
        }

        tensuraTno$scanRedirectActive = true;
        BlockPos center = new BlockPos(
                lower.getX() + MoreSkillsPathsPortalScanScheduler.HORIZONTAL_RADIUS,
                lower.getY() + MoreSkillsPathsPortalScanScheduler.VERTICAL_RADIUS,
                lower.getZ() + MoreSkillsPathsPortalScanScheduler.HORIZONTAL_RADIUS
        );
        return tensuraTno$portalScan.nextBatch(level, level.getGameTime(), center);
    }
}
