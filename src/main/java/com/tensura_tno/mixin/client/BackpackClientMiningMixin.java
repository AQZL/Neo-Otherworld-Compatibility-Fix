package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.toolswap.ClientMining;
import com.tensura_tno.compat.toolswap.SwapResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(MultiPlayerGameMode.class)
abstract class BackpackClientMiningMixin implements ClientMining {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean isDestroying;
    @Shadow private BlockPos destroyBlockPos;
    @Shadow private ItemStack destroyingItem;
    @Shadow private float destroyProgress;
    @Shadow private float destroyTicks;
    @Shadow private int destroyDelay;

    @Unique private int tnoToolSwap$sequence = -1;
    @Unique private BlockPos tnoToolSwap$pos;
    @Unique private boolean tnoToolSwap$ended;
    @Unique private static final BlockPos tnoToolSwap$noTarget =
            new BlockPos(0, Integer.MIN_VALUE, 0);

    @ModifyArg(method = {"startPrediction", "startDestroyBlock", "stopDestroyBlock"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"), index = 0)
    private Packet<?> tnoToolSwap$trackAction(Packet<?> packet) {
        if (packet instanceof ServerboundPlayerActionPacket dig) {
            if (dig.getAction() == Action.START_DESTROY_BLOCK) {
                tnoToolSwap$sequence = dig.getSequence();
                tnoToolSwap$pos = dig.getPos();
                tnoToolSwap$ended = false;
            } else if ((dig.getAction() == Action.ABORT_DESTROY_BLOCK || dig.getAction() == Action.STOP_DESTROY_BLOCK)
                    && dig.getPos().equals(tnoToolSwap$pos)) {
                tnoToolSwap$ended = true;
            }
        }
        return packet;
    }

    @Override
    public void tnoToolSwap$apply(SwapResult result) {
        if (result.sequence() != tnoToolSwap$sequence || !result.pos().equals(tnoToolSwap$pos)) return;
        tnoToolSwap$sequence = -1;
        if (isDestroying) minecraft.level.destroyBlockProgress(minecraft.player.getId(), destroyBlockPos, -1);
        isDestroying = false;

        destroyBlockPos = tnoToolSwap$noTarget;
        destroyingItem = ItemStack.EMPTY;
        destroyProgress = 0;
        destroyTicks = 0;
        if (!result.miningStarted() || tnoToolSwap$ended) return;

        var player = minecraft.player;
        if (result.slot() == player.getInventory().selected && minecraft.screen == null
                && player.isAlive() && minecraft.options.keyAttack.isDown()) {
            isDestroying = true;
            destroyBlockPos = result.pos();
            destroyingItem = player.getMainHandItem();
            destroyDelay = 0;
        } else {
            minecraft.getConnection().send(new ServerboundPlayerActionPacket(
                    Action.ABORT_DESTROY_BLOCK, result.pos(), Direction.DOWN));
        }
    }
}
