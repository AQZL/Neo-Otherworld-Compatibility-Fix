package com.tensura_tno.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.tensura_tno.compat.toolswap.SwapClick;
import com.tensura_tno.compat.toolswap.SwapResult;
import com.tensura_tno.compat.toolswap.SwapSeen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerGameMode.class)
abstract class BackpackServerMiningMixin implements SwapSeen.Listener {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;
    @Unique private BlockPos tnoToolSwap$finished;
    @Unique private ResourceLocation tnoToolSwap$finishedLevel;
    @Unique private int tnoToolSwap$pendingSequence = -1;
    @Unique private ResourceLocation tnoToolSwap$pendingLevel;

    @Override
    public void tnoToolSwap$seen(SwapSeen seen) {
        if (seen.sequence() == tnoToolSwap$pendingSequence && seen.dimension().equals(tnoToolSwap$pendingLevel)) {
            tnoToolSwap$pendingSequence = -1;
            tnoToolSwap$pendingLevel = null;
        }
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void tnoToolSwap$changeLevel(ServerLevel next, CallbackInfo ci) {
        if (level != next) {
            tnoToolSwap$pendingSequence = -1;
            tnoToolSwap$pendingLevel = null;
            tnoToolSwap$finished = null;
            tnoToolSwap$finishedLevel = null;
        }
    }

    @WrapOperation(method = "handleBlockBreakAction", at = @At(value = "INVOKE", target =
            "Lnet/neoforged/neoforge/common/CommonHooks;onLeftClickBlock(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;)Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;"))
    private LeftClickBlock tnoToolSwap$observeClick(Player digger, BlockPos pos, Direction face, Action action,
                                                            Operation<LeftClickBlock> original,
                                                            @Share("swapped") LocalBooleanRef swapped) {
        if (action == Action.START_DESTROY_BLOCK && pos.equals(tnoToolSwap$finished)) {
            tnoToolSwap$finished = null;
            tnoToolSwap$finishedLevel = null;
        }
        SwapClick click = new SwapClick(digger, pos, action);
        LeftClickBlock event = click.dispatch(() -> original.call(digger, pos, face, action));
        swapped.set(click.swapped());
        return event;
    }

    @ModifyExpressionValue(method = "handleBlockBreakAction", at = @At(value = "INVOKE", target =
            "Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;isCanceled()Z"))
    private boolean tnoToolSwap$ignoreFinishedDig(boolean canceled, BlockPos pos, Action action) {
        return canceled || (action != Action.START_DESTROY_BLOCK && level.dimension().location().equals(tnoToolSwap$finishedLevel)
                && pos.equals(tnoToolSwap$finished));
    }

    @Inject(method = "handleBlockBreakAction", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target =
            "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyPos:Lnet/minecraft/core/BlockPos;"))
    private void tnoToolSwap$digStarted(BlockPos pos, Action action, Direction face, int height, int sequence,
                                                CallbackInfo ci, @Share("mining") LocalBooleanRef mining) {
        mining.set(true);
    }

    @Inject(method = "handleBlockBreakAction", at = @At("RETURN"))
    private void tnoToolSwap$syncResult(BlockPos pos, Action action, Direction face, int height, int sequence,
                                                CallbackInfo ci, @Share("swapped") LocalBooleanRef swapped,
                                                @Share("mining") LocalBooleanRef mining) {
        if (action != Action.START_DESTROY_BLOCK) return;
        ResourceLocation dimension = level.dimension().location();
        if (swapped.get()) {
            tnoToolSwap$pendingSequence = sequence;
            tnoToolSwap$pendingLevel = dimension;
        } else if (tnoToolSwap$pendingSequence < 0 || !dimension.equals(tnoToolSwap$pendingLevel)) {
            return;
        }
        if (!mining.get()) {
            tnoToolSwap$finished = pos.immutable();
            tnoToolSwap$finishedLevel = dimension;
        }
        int slot = player.getInventory().selected;
        List<Packet<? super ClientGamePacketListener>> updates = new ArrayList<>(4);
        updates.add(new ClientboundContainerSetSlotPacket(
                ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot, player.getMainHandItem()));
        if (level.isInWorldBounds(pos) && player.canInteractWithBlock(pos, 1.0) && level.hasChunkAt(pos)) {
            updates.add(new ClientboundBlockUpdatePacket(level, pos));
        }

        updates.add(new ClientboundBlockChangedAckPacket(sequence));
        updates.add(new ClientboundCustomPayloadPacket(
                new SwapResult(dimension, pos, sequence, slot, mining.get(), swapped.get())));
        player.connection.send(new ClientboundBundlePacket(updates));
    }
}
