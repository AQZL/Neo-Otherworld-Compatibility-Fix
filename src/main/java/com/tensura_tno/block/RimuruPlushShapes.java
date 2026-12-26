package com.tensura_tno.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class RimuruPlushShapes {
    private static final int HORIZONTAL_RESOLUTION = 64;

    private static final VoxelShape[] STANDING = rotations(Shapes.or(
            box(4.875, 7.625, 5.125, 11.125, 13.75, 11),
            box(5.75, 4.125, 6.375, 10.25, 8.625, 9.625),
            box(4, 3.5, 7, 6.375, 8.25, 9),
            box(9.625, 3.5, 7, 12, 8.25, 9),
            box(6.125, 0, 6.625, 9.875, 4.5, 9)));

    private static final VoxelShape[] SITTING = rotations(Shapes.or(
            box(4.875, 3.625, 5.75, 11.125, 9.625, 11.5),
            box(5.75, 0, 6.875, 10.25, 4.625, 10.25),
            box(3.75, 0, 7.5, 6.5, 4.875, 9.875),
            box(9.5, 0, 7.5, 12.25, 4.875, 9.875),
            box(5.875, 0, 4, 10.125, 2.375, 8.625)));

    private RimuruPlushShapes() {
    }

    static VoxelShape get(Direction facing, boolean sitting) {
        return get(rotationStep(facing, 0), sitting);
    }

    static VoxelShape get(int step, boolean sitting) {
        return (sitting ? SITTING : STANDING)[step & 15];
    }

    static int rotationStep(Direction facing, int offset) {
        int cardinalStep = switch (facing) {
            case EAST -> 4;
            case SOUTH -> 8;
            case WEST -> 12;
            default -> 0;
        };
        return (cardinalStep + offset) & 15;
    }

    static Direction facingForStep(int step) {
        return switch ((step & 15) / 4) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            case 3 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    static int placementStep(float playerYaw) {
        return Mth.floor(playerYaw / 22.5F + 0.5F) & 15;
    }

    private static VoxelShape box(double minX, double minY, double minZ,
                                  double maxX, double maxY, double maxZ) {
        double ratio = RimuruPlushBlock.MODEL_SCALE / 0.55;
        return Shapes.box((8 + (minX - 8) * ratio) / 16, minY * ratio / 16, (8 + (minZ - 8) * ratio) / 16,
                (8 + (maxX - 8) * ratio) / 16, maxY * ratio / 16, (8 + (maxZ - 8) * ratio) / 16);
    }

    static VoxelShape[] rotations(VoxelShape north) {
        VoxelShape[] shapes = new VoxelShape[16];
        VoxelShape shape = north.optimize();
        for (int turn = 0; turn < 4; turn++) {
            shapes[turn * 4] = shape;
            for (int offset = 1; offset < 4; offset++) {
                shapes[turn * 4 + offset] = rotateFine(shape, offset * Math.PI / 8);
            }
            VoxelShape[] rotated = {Shapes.empty()};
            shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    rotated[0] = Shapes.or(rotated[0],
                            Shapes.box(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX)));
            shape = rotated[0].optimize();
        }
        return shapes;
    }

    private static VoxelShape rotateFine(VoxelShape shape, double radians) {
        List<AABB> boxes = shape.toAabbs();
        double[] heights = boxes.stream().flatMapToDouble(box -> DoubleStream.of(box.minY, box.maxY))
                .distinct().sorted().toArray();
        double[] horizontal = new double[HORIZONTAL_RESOLUTION + 1];
        Arrays.setAll(horizontal, index -> (double) index / HORIZONTAL_RESOLUTION);
        BitSetDiscreteVoxelShape voxels = new BitSetDiscreteVoxelShape(
                HORIZONTAL_RESOLUTION, heights.length - 1, HORIZONTAL_RESOLUTION);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double halfCell = 0.5 / HORIZONTAL_RESOLUTION;

        for (AABB box : boxes) {
            double originalX = (box.minX + box.maxX) / 2 - 0.5;
            double originalZ = (box.minZ + box.maxZ) / 2 - 0.5;
            double centreX = 0.5 + originalX * cos - originalZ * sin;
            double centreZ = 0.5 + originalX * sin + originalZ * cos;
            double halfX = box.getXsize() / 2;
            double halfZ = box.getZsize() / 2;
            double extentX = Math.abs(cos) * halfX + Math.abs(sin) * halfZ;
            double extentZ = Math.abs(sin) * halfX + Math.abs(cos) * halfZ;
            int minY = Arrays.binarySearch(heights, box.minY);
            int maxY = Arrays.binarySearch(heights, box.maxY);

            for (int x = 0; x < HORIZONTAL_RESOLUTION; x++) {
                double dx = horizontal[x] + halfCell - centreX;
                if (Math.abs(dx) >= extentX + halfCell) continue;
                for (int z = 0; z < HORIZONTAL_RESOLUTION; z++) {
                    double dz = horizontal[z] + halfCell - centreZ;
                    if (Math.abs(dz) >= extentZ + halfCell) continue;

                    double cellProjection = halfCell * (Math.abs(cos) + Math.abs(sin));
                    if (Math.abs(dx * cos + dz * sin) >= halfX + cellProjection
                            || Math.abs(-dx * sin + dz * cos) >= halfZ + cellProjection) continue;
                    for (int y = minY; y < maxY; y++) {
                        voxels.fill(x, y, z);
                    }
                }
            }
        }
        return new RotatedVoxelShape(voxels, horizontal, heights, shape, cos, sin);
    }

    private static final class RotatedVoxelShape extends ArrayVoxelShape {
        private final List<OutlineEdge> outline;

        private RotatedVoxelShape(BitSetDiscreteVoxelShape voxels, double[] horizontal, double[] heights,
                                  VoxelShape source, double cos, double sin) {
            super(voxels, horizontal, heights, horizontal);
            List<OutlineEdge> edges = new ArrayList<>();
            source.forAllEdges((x1, y1, z1, x2, y2, z2) -> edges.add(new OutlineEdge(
                    0.5 + (x1 - 0.5) * cos - (z1 - 0.5) * sin, y1,
                    0.5 + (x1 - 0.5) * sin + (z1 - 0.5) * cos,
                    0.5 + (x2 - 0.5) * cos - (z2 - 0.5) * sin, y2,
                    0.5 + (x2 - 0.5) * sin + (z2 - 0.5) * cos)));
            outline = List.copyOf(edges);
        }

        @Override
        public void forAllEdges(Shapes.DoubleLineConsumer consumer) {
            for (OutlineEdge edge : outline) {
                consumer.consume(edge.x1, edge.y1, edge.z1, edge.x2, edge.y2, edge.z2);
            }
        }
    }

    private record OutlineEdge(double x1, double y1, double z1, double x2, double y2, double z2) {
    }
}
