package com.tensura_tno.compat.chronodawn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

public final class ChronoDawnEngineRooms {
    private static final Comparator<BlockPos> BLOCK_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getZ)
            .thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getX);

    private ChronoDawnEngineRooms() { }

    public static @Nullable BoundingBox findRoom(ServerLevel level, Structure depths, BlockPos player) {
        var chunks = level.getChunkSource();
        LevelChunk current = chunks.getChunkNow(player.getX() >> 4, player.getZ() >> 4);
        if (current == null) return null;
        var references = current.getReferencesForStructure(depths);
        if (references.isEmpty()) return null;
        for (var it = references.iterator(); it.hasNext();) {
            long ref = it.nextLong();
            LevelChunk origin = chunks.getChunkNow(ChunkPos.getX(ref), ChunkPos.getZ(ref));
            if (origin == null) continue;
            StructureStart start = origin.getStartForStructure(depths);
            if (start == null || !start.isValid()) continue;
            for (var piece : start.getPieces()) {
                if (!(piece instanceof PoolElementStructurePiece)) continue;
                BoundingBox box = piece.getBoundingBox();
                if (isEngineRoom(box) && box.isInside(player)) return box;
            }
        }
        return null;
    }

    static boolean isEngineRoom(BoundingBox box) {
        return box.getXSpan() == 30 && box.getYSpan() == 17 && box.getZSpan() == 30;
    }

    public static Iterable<BlockPos> markerCandidates(ServerLevel level, BoundingBox room) {
        return markerCandidates(room, (x, z) -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            return chunk == null ? null : chunk.getBlockEntitiesPos();
        });
    }

    static List<BlockPos> markerCandidates(BoundingBox room, LoadedBlockEntities loaded) {
        List<BlockPos> candidates = new ArrayList<>();
        for (int x = room.minX() >> 4; x <= room.maxX() >> 4; x++) {
            for (int z = room.minZ() >> 4; z <= room.maxZ() >> 4; z++) {
                Set<BlockPos> positions = loaded.inChunk(x, z);

                if (positions == null) return List.of();
                for (BlockPos pos : positions) {
                    if (room.isInside(pos)) candidates.add(pos);
                }
            }
        }
        candidates.sort(BLOCK_ORDER);
        return candidates;
    }

    @FunctionalInterface
    interface LoadedBlockEntities {
        @Nullable Set<BlockPos> inChunk(int x, int z);
    }
}
