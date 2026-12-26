package com.tensura_tno.client.race;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.Random;
import java.util.UUID;
import java.util.function.Function;

final class WightPattern {
    enum Part {
        HEAD(8, 8, 8, m -> m.head, m -> m.hat),
        BODY(8, 12, 4, m -> m.body, m -> m.jacket),
        RIGHT_ARM(4, 12, 4, m -> m.rightArm, m -> m.rightSleeve),
        LEFT_ARM(4, 12, 4, m -> m.leftArm, m -> m.leftSleeve),
        RIGHT_LEG(4, 12, 4, m -> m.rightLeg, m -> m.rightPants),
        LEFT_LEG(4, 12, 4, m -> m.leftLeg, m -> m.leftPants);

        final int width, height, depth;
        final Function<HumanoidModel<?>, ModelPart> base;
        final Function<PlayerModel<?>, ModelPart> wear;

        Part(int width, int height, int depth, Function<HumanoidModel<?>, ModelPart> base,
             Function<PlayerModel<?>, ModelPart> wear) {
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.base = base;
            this.wear = wear;
        }

        int width(boolean slim) {
            return slim && (this == RIGHT_ARM || this == LEFT_ARM) ? 3 : width;
        }

        boolean limb() { return width == 4; }
    }

    static final Part[] PARTS = Part.values();
    private final boolean[][] masks = new boolean[PARTS.length][];

    private WightPattern(Random random) {
        double target = 0.40 + random.nextDouble() * 0.20;
        for (Part part : PARTS) {
            double share = target + (random.nextDouble() - 0.5) * (part.limb() ? 0.66 : 0.38);
            boolean flip = random.nextBoolean();
            boolean middle = part.limb() && random.nextInt(3) == 0;
            int span = part.limb() ? part.height : part.width;
            int across = part.limb() ? part.width : part.height;
            double phase = random.nextDouble() * Math.PI * 2;
            double slope = (random.nextDouble() - 0.5) * (part == Part.HEAD ? 0.65 : 1.1);
            boolean[] mask = new boolean[part.width * part.height * part.depth];
            masks[part.ordinal()] = mask;
            for (int t = 0; t < across; t++) {
                for (int z = 0; z < part.depth; z++) {
                    double edge = span * share + slope * (t - (across - 1) * 0.5)
                            + 1.15 * Math.sin(phase + t * 1.12 + z * 0.65)
                            + 0.75 * Math.cos(phase - t * 0.72 + z * 1.44) + random.nextDouble() - 0.5;
                    int cut = Math.clamp(Math.round(edge), 1, span - 1);
                    if (part == Part.HEAD && z == 0) {
                        cut = switch (t) {
                            case 3, 4 -> 4;
                            case 2 -> Math.sin(phase) > 0 ? 3 : 5;
                            case 5 -> Math.sin(phase) > 0 ? 5 : 3;
                            default -> Math.clamp(cut, 2, 6);
                        };
                    }
                    int start = 0;
                    if (middle) {
                        cut = Math.min(cut, span - 3);
                        double offset = 1.1 * Math.cos(phase + t * 1.4 - z * 0.8);
                        start = Math.clamp(Math.round((span - cut) * 0.5 + offset), 1, span - cut - 1);
                    }
                    for (int i = 0; i < span; i++) {
                        int x = part.limb() ? t : i;
                        int y = part.limb() ? i : t;
                        int position = flip ? span - 1 - i : i;
                        mask[(y * part.depth + z) * part.width + x] = position >= start && position < start + cut;
                    }
                }
            }
        }
    }

    static WightPattern forPlayer(UUID id) {
        long seed = id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 23);
        Random random = new Random(seed ^ (seed >>> 32));
        WightPattern result;
        do {
            result = new WightPattern(random);
        } while (!result.fits(false) || !result.fits(true));
        return result;
    }

    boolean bone(Part part, int width, int x, int y, int z) {
        int column = (2 * x + 1) * part.width / (2 * width);
        return masks[part.ordinal()][(y * part.depth + z) * part.width + column];
    }

    private boolean fits(boolean slim) {
        int total = 0, selected = 0;
        for (Part part : PARTS) {
            int w = part.width(slim), h = part.height, d = part.depth;
            for (int y = 0; y < h; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
                int faces = (x == 0 || x == w - 1 ? 1 : 0) + (y == 0 || y == h - 1 ? 1 : 0)
                        + (z == 0 || z == d - 1 ? 1 : 0);
                total += faces;
                if (bone(part, w, x, y, z)) selected += faces;
            }
        }
        return selected * 5 >= total * 2 && selected * 5 <= total * 3;
    }
}
