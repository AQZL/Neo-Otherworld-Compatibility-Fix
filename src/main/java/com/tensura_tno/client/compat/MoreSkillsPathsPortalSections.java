package com.tensura_tno.client.compat;

import java.util.BitSet;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import static com.tensura_tno.client.compat.MoreSkillsPathsPortalScanScheduler.HORIZONTAL_RADIUS;
import static com.tensura_tno.client.compat.MoreSkillsPathsPortalScanScheduler.VERTICAL_RADIUS;

final class MoreSkillsPathsPortalSections {
    private static final ResourceLocation PORTAL_ID = ResourceLocation.fromNamespaceAndPath("tensuramoreskills", "paths_portal");
    private static final int WIDTH = HORIZONTAL_RADIUS * 2 / 16 + 1;
    private static final int HEIGHT = VERTICAL_RADIUS * 2 / 16 + 1;
    private static final int COLUMN_HEIGHT = VERTICAL_RADIUS * 2 + 1;

    private final int minX, minY, minZ;
    private final int[] columns = new int[WIDTH * WIDTH];
    private boolean any;

    MoreSkillsPathsPortalSections(BlockPos center) {
        minX = (center.getX() - HORIZONTAL_RADIUS) >> 4;
        minY = (center.getY() - VERTICAL_RADIUS) >> 4;
        minZ = (center.getZ() - HORIZONTAL_RADIUS) >> 4;
    }

    static BitSet findCandidates(ClientLevel level, BlockPos center, int[] columnX, int[] columnZ) {
        Block portal = BuiltInRegistries.BLOCK.getOptional(PORTAL_ID).orElse(null);
        if (portal == null) return null;
        Predicate<BlockState> isPortal = state -> state.is(portal);
        var mask = new MoreSkillsPathsPortalSections(center);
        for (int x = mask.minX; x < mask.minX + WIDTH; x++) {
            for (int z = mask.minZ; z < mask.minZ + WIDTH; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int y = mask.minY; y < mask.minY + HEIGHT; y++) {
                    int i = level.getSectionIndexFromSectionY(y);
                    if (i >= 0 && i < sections.length && !sections[i].hasOnlyAir() && sections[i].maybeHas(isPortal)) {
                        mask.include(x, y, z);
                    }
                }
            }
        }
        return mask.positions(center, columnX, columnZ);
    }

    void include(int sectionX, int sectionY, int sectionZ) {
        columns[(sectionX - minX) * WIDTH + sectionZ - minZ] |= 1 << (sectionY - minY);
        any = true;
    }

    BitSet positions(BlockPos center, int[] columnX, int[] columnZ) {
        BitSet result = new BitSet();
        if (!any) return result;
        int bottomY = center.getY() - VERTICAL_RADIUS;
        for (int col = 0; col < columnX.length; col++) {
            int x = ((center.getX() + columnX[col]) >> 4) - minX;
            int z = ((center.getZ() + columnZ[col]) >> 4) - minZ;
            int mask = columns[x * WIDTH + z];
            for (int bits = mask; bits != 0; bits &= bits - 1) {
                int sectionY = minY + Integer.numberOfTrailingZeros(bits);
                int sectionBottom = (sectionY << 4) - bottomY;
                int start = col * COLUMN_HEIGHT + Math.max(0, sectionBottom);
                int end = col * COLUMN_HEIGHT + Math.min(COLUMN_HEIGHT, sectionBottom + 16);
                result.set(start, end);
            }
        }
        return result;
    }
}
