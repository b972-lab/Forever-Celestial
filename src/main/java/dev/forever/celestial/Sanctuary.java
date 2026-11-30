package dev.forever.celestial;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class Sanctuary {
    static final int FLOOR = 80;

    static void build(ServerLevel world) {
        BlockPos revision = new BlockPos(0, FLOOR - 4, 0);
        if (world.getBlockState(revision).is(Blocks.LODESTONE)) return;
        if (!world.getBlockState(new BlockPos(0, FLOOR - 3, 0)).is(Blocks.LODESTONE)) buildFoundation(world);
        buildApse(world);
        place(world, 0, FLOOR - 4, 0, Blocks.LODESTONE);
    }

    private static void buildFoundation(ServerLevel world) {
        for (int x = -36; x <= 36; x++) {
            for (int z = -36; z <= 36; z++) {
                double radius = Math.hypot(x, z);
                if (radius > 36) continue;
                Block stone = radius > 34 || Math.abs(radius - 22) < .55
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES;
                if (Math.abs(radius - 15) < .55 || Math.abs(radius - 31) < .55
                        || (Math.abs(x) <= 1 && z > 15)) stone = Blocks.SMOOTH_QUARTZ;
                if ((x + z) % 7 == 0 && stone == Blocks.DEEPSLATE_TILES) stone = Blocks.POLISHED_DEEPSLATE;
                place(world, x, FLOOR - 1, z, stone);
                if (radius <= 34) place(world, x, FLOOR - 2, z, Blocks.BLACKSTONE);
            }
        }
        for (int i = 0; i < 12; i++) {
            double angle = (i + .5) * Math.PI / 6;
            int x = (int) Math.round(29 * Math.cos(angle));
            int z = (int) Math.round(29 * Math.sin(angle));
            int height = 13 + (i * 7 % 9);
            for (int y = 0; y < height; y++) {
                int width = y < 2 || y > height - 3 ? 2 : 1;
                for (int dx = -width; dx <= width; dx++) {
                    for (int dz = -width; dz <= width; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) == width * 2 && width == 2) continue;
                        place(world, x + dx, FLOOR + y, z + dz,
                                y == 2 || y == height - 2 ? Blocks.GILDED_BLACKSTONE : Blocks.QUARTZ_PILLAR);
                    }
                }
            }
            place(world, x, FLOOR + height, z, Blocks.SHROOMLIGHT);
        }
        for (int side : new int[]{-1, 1}) {
            int x = side * 13;
            int z = -19;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    place(world, x + dx, FLOOR, z + dz, Blocks.POLISHED_BLACKSTONE_BRICKS);
                    if (Math.abs(dx) < 3 && Math.abs(dz) < 2) {
                        place(world, x + dx, FLOOR + 1, z + dz, Blocks.CHISELED_QUARTZ_BLOCK);
                    }
                }
            }
            for (int y = 2; y <= 6; y++) {
                place(world, x - 1, FLOOR + y, z, Blocks.SMOOTH_QUARTZ);
                if (side == 1 || y < 5) place(world, x + 1, FLOOR + y, z, Blocks.SMOOTH_QUARTZ);
            }
            for (int y = 6; y <= 9; y++) {
                for (int dx = -2; dx <= 2; dx++) {
                    if (y == 9 && dx == side * 2) continue;
                    place(world, x + dx, FLOOR + y, z, Blocks.QUARTZ_BRICKS);
                }
                place(world, x - 3, FLOOR + y, z, Blocks.SMOOTH_QUARTZ);
            }
            if (side == 1) {
                place(world, x, FLOOR + 10, z, Blocks.QUARTZ_BRICKS);
                place(world, x, FLOOR + 11, z, Blocks.CHISELED_QUARTZ_BLOCK);
            }
            for (int n = 0; n < 7; n++) {
                int dx = side * (3 + n / 2);
                place(world, x + dx, FLOOR + 10 + n, z - n / 3, Blocks.CALCITE);
                if (n % 2 == 0) place(world, x + dx - side, FLOOR + 10 + n, z - n / 3, Blocks.QUARTZ_BRICKS);
            }
            for (int n = 0; n < 4; n++) {
                int fx = x + side * (7 + n * 2);
                int fy = FLOOR + 6 + (n * 5 % 11);
                int fz = z + 2 + n * 3;
                for (int dx = 0; dx < 3; dx++) {
                    place(world, fx + side * dx, fy + dx / 2, fz, Blocks.CRACKED_DEEPSLATE_TILES);
                    place(world, fx + side * dx, fy + dx / 2, fz + 1, Blocks.GILDED_BLACKSTONE);
                }
            }
        }
        place(world, 0, FLOOR - 3, 0, Blocks.LODESTONE);
    }

    private static void buildApse(ServerLevel world) {
        // The worn processional inlay is flush with the combat floor.
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                double radius = Math.hypot(x, z);
                int diamond = Math.abs(x) + Math.abs(z);
                if (radius < 18 && (diamond == 8 || diamond == 19
                        || Math.abs(radius - 13.5) < .42)) {
                    place(world, x, FLOOR - 1, z, diamond == 8 ? Blocks.GILDED_BLACKSTONE
                            : Blocks.POLISHED_TUFF);
                }
            }
        }

        // A stepped, open-backed apse frames the boss from the entrance.
        for (int x = -12; x <= 12; x++) {
            for (int z = -25; z <= -20; z++) {
                if (Math.abs(x) + z > -11) continue;
                place(world, x, FLOOR, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                if (z <= -22) place(world, x, FLOOR + 1, z, Blocks.CHISELED_TUFF_BRICKS);
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int y = 1; y <= 12; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = side * 10 + dx;
                    place(world, x, FLOOR + y, -24, y % 4 == 0 ? Blocks.CHISELED_TUFF_BRICKS
                            : Blocks.DEEPSLATE_BRICKS);
                    place(world, x, FLOOR + y, -23, dx == 0 ? Blocks.QUARTZ_PILLAR
                            : Blocks.POLISHED_BLACKSTONE);
                }
            }
            for (int step = 0; step < 11; step++) {
                if ((side == -1 && step >= 8) || (side == 1 && step == 10)) continue;
                int x = side * (10 - step);
                int archHeight = 12 + (int) Math.round(7 * Math.sqrt(1 - Math.pow((10 - step) / 10.0, 2)));
                for (int dy = -1; dy <= 1; dy++) {
                    place(world, x, FLOOR + archHeight + dy, -24, Blocks.DEEPSLATE_BRICKS);
                    place(world, x, FLOOR + archHeight + dy, -23, dy == 0
                            ? Blocks.QUARTZ_BRICKS : Blocks.POLISHED_BLACKSTONE);
                }
            }
            for (int n = 0; n < 4; n++) {
                int x = side * (5 + n * 3);
                int z = -22 + n;
                place(world, x, FLOOR + 1, z, Blocks.CUT_COPPER);
                place(world, x, FLOOR + 2, z, Blocks.OCHRE_FROGLIGHT);
                place(world, x, FLOOR + 3, z, Blocks.POLISHED_BLACKSTONE_SLAB);
            }
        }
    }

    private static void place(ServerLevel world, int x, int y, int z, Block block) {
        world.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
