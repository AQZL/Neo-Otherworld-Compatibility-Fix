package com.tensura_tno.client.race;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tensura_tno.client.race.WightPattern.Part;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

final class WightMesh {
    private static final Direction[] FACES = Direction.values();
    final ModelPart skin, wear, bone;
    final boolean boneGrip;

    WightMesh(WightPattern pattern, Part part, int width, ModelPart source, ModelPart clothing, ModelPart skeleton) {
        var random = RandomSource.create(0);
        var player = source.getRandomCube(random);
        var bones = skeleton.getRandomCube(random);
        int dx = Math.round(bones.minX - player.minX);
        int dz = Math.round(bones.minZ - player.minZ);
        var flesh = new ArrayList<ModelPart.Cube>();
        var outer = new ArrayList<ModelPart.Cube>();
        var exposed = new ArrayList<ModelPart.Cube>();
        var layer = clothing.getRandomCube(random);
        int w = width, h = part.height, d = part.depth;
        int bw = Math.round(bones.maxX - bones.minX), bd = Math.round(bones.maxZ - bones.minZ);
        var skinBox = new Box(part, player, w, h, d, false, false, 0);
        var wearBox = new Box(part, layer, w, h, d, false, true, part == Part.HEAD ? 0.5f : 0.25f);
        var boneBox = new Box(part, bones, bw, h, bd, true, false, 0);
        for (Direction face : FACES) {
            surface(face, w, h, d, (x, y, z) -> !pattern.bone(part, w, x, y, z),
                    (x, y, z, a, b, c) -> {
                        skinBox.add(flesh, face, x, y, z, a, b, c);
                        wearBox.add(outer, face, x, y, z, a, b, c);
                    });
            surface(face, bw, h, bd, (x, y, z) -> {
                int px = x + dx, pz = z + dz;
                if (!pattern.bone(part, w, px, y, pz)) return false;
                int nx = px + face.getStepX(), nz = pz + face.getStepZ();
                return nx < 0 || nx >= w || nz < 0 || nz >= d || pattern.bone(part, w, nx, y, nz);
            },
                    (x, y, z, a, b, c) -> boneBox.add(exposed, face, x, y, z, a, b, c));
        }
        if (part.limb()) {
            for (int y = 0; y < h; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
                if (pattern.bone(part, w, x, y, z)) continue;
                for (Direction face : FACES) {
                    int nx = x + face.getStepX(), ny = y + face.getStepY(), nz = z + face.getStepZ();
                    if (nx < 0 || nx >= w || ny < 0 || ny >= h || nz < 0 || nz >= d) continue;
                    if (nx >= dx && nx < dx + bw && nz >= dz && nz < dz + bd) continue;
                    if (pattern.bone(part, w, nx, ny, nz)) skinBox.add(flesh, face, x, y, z, 1, 1, 1);
                }
            }
        }
        skin = new ModelPart(flesh, Map.of());
        wear = new ModelPart(outer, Map.of());
        bone = new ModelPart(exposed, Map.of());
        boneGrip = pattern.bone(part, w, w / 2, h - 1, d / 2);
    }

    private interface Mask { boolean test(int x, int y, int z); }
    private interface Rectangle { void add(int x, int y, int z, int w, int h, int d); }

    private static void surface(Direction face, int w, int h, int d, Mask mask, Rectangle out) {
        boolean side = face.getAxis() == Direction.Axis.X, end = face.getAxis() == Direction.Axis.Y;
        int columns = side ? d : w, rows = end ? d : h;
        int x = face == Direction.EAST ? w - 1 : 0, y = face == Direction.UP ? h - 1 : 0;
        int z = face == Direction.SOUTH ? d - 1 : 0;
        int[] bits = new int[rows];
        for (int v = 0; v < rows; v++) for (int u = 0; u < columns; u++) {
            if (mask.test(side ? x : u, end ? y : v, side ? u : end ? v : z)) bits[v] |= 1 << u;
        }
        for (int v = 0; v < rows; v++) while (bits[v] != 0) {
            int u = Integer.numberOfTrailingZeros(bits[v]);
            int du = Integer.numberOfTrailingZeros(~(bits[v] >>> u));
            int strip = ((1 << du) - 1) << u;
            int dv = 0;
            while (v + dv < rows && (bits[v + dv] & strip) == strip) bits[v + dv++] &= ~strip;
            out.add(side ? x : u, end ? y : v, side ? u : end ? v : z,
                    side ? 1 : du, end ? 1 : dv, side ? du : end ? dv : 1);
        }
    }

    private record Box(Part part, ModelPart.Cube cube, int w, int h, int d, boolean skeleton, boolean wear, float grow) {
        void add(List<ModelPart.Cube> cubes, Direction face, int x, int y, int z, int a, int b, int c) {
            boolean mirror = skeleton && (part == Part.LEFT_ARM || part == Part.LEFT_LEG);
            Direction local = mirror && face.getAxis() == Direction.Axis.X ? face.getOpposite() : face;
            int px = mirror ? w - x - a : x;
            int u = switch (part) {
                case HEAD -> wear ? 32 : 0;
                case BODY -> 16;
                case RIGHT_ARM -> 40;
                case LEFT_ARM -> skeleton ? 40 : wear ? 48 : 32;
                case RIGHT_LEG -> 0;
                case LEFT_LEG -> skeleton || wear ? 0 : 16;
            };
            int v = part == Part.HEAD ? 0 : !skeleton && (part == Part.LEFT_LEG || part == Part.LEFT_ARM)
                    ? 48 : wear ? 32 : 16;
            u += switch (local) {
                case DOWN, NORTH -> d + px - c;
                case UP -> d + w + px - c - a;
                case WEST -> d - z - c;
                case EAST -> d + w + z - c - a;
                case SOUTH -> 2 * d + 2 * w - px - 2 * a - 2 * c;
            };
            v += local.getAxis() == Direction.Axis.Y ? d - z - c : d + y - c;

            float gx = grow * a / w, gy = grow * b / h, gz = grow * c / d;
            cubes.add(new ModelPart.Cube(u, v,
                    cube.minX + x + grow * (2f * x / w - 1) + gx,
                    cube.minY + y + grow * (2f * y / h - 1) + gy,
                    cube.minZ + z + grow * (2f * z / d - 1) + gz,
                    a, b, c, gx, gy, gz, mirror, 64, skeleton ? 32 : 64, EnumSet.of(local)));
        }
    }

    static void draw(ModelPart piece, ModelPart source, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        if (!source.visible || source.skipDraw) return;
        piece.copyFrom(source);
        piece.render(pose, buffer, light, overlay, color);
    }
}
