package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;

import static net.blafteam.blafcraft_lb.expedition.ExpeditionMap.put;

/** Боковые помещения и ориентиры. Центральный путь и точки ресурсов задаёт ExpeditionMap. */
final class Settlement {
    static void wings(ServerLevel level, int floor, boolean abandoned) {
        for (int side : new int[]{-1, 1}) {
            int center = side < 0 ? -6 : 6;
            for (int dx = -5; dx <= 5; dx++) {
                for (int distance = 6; distance <= 17; distance++) {
                    int x = center + dx, z = side * distance;
                    boolean wall = Math.abs(dx) == 5 || distance == 17 || distance == 6 && Math.abs(dx) > 2;
                    put(level, x, floor, z, abandoned ? Blocks.POLISHED_DEEPSLATE : Blocks.SPRUCE_PLANKS);
                    for (int h = 1; h <= 6; h++) {
                        put(level, x, floor + h, z, wall || h == 6 ? Blocks.STONE_BRICKS : Blocks.AIR);
                    }
                }
            }
            // Арка входа сужается ступенями к замковому камню; проём остаётся проходимым.
            for (int sign : new int[]{-1, 1}) {
                for (int h = 1; h <= 4; h++) put(level, center + 3 * sign, floor + h, 6 * side, Blocks.CHISELED_DEEPSLATE);
                put(level, center + 2 * sign, floor + 4, 6 * side, Blocks.DEEPSLATE_BRICKS);
                put(level, center + sign, floor + 5, 6 * side, Blocks.CUT_COPPER);
            }
            put(level, center, floor + 5, 6 * side, Blocks.OXIDIZED_CUT_COPPER);
            for (int dx : new int[]{-3, 0, 3}) {
                int x = center + dx;
                put(level, x, floor + 4, 16 * side, abandoned ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
                put(level, x, floor + 4, 15 * side, abandoned ? Blocks.CYAN_STAINED_GLASS : Blocks.ORANGE_STAINED_GLASS);
                put(level, x, floor + 1, 14 * side, abandoned ? Content.VEIN.get() : Blocks.BARREL);
                if (abandoned) put(level, x, floor + 2, 14 * side, Content.CLUSTER.get());
            }
            if (abandoned) {
                for (int z = 9; z <= 14; z++) {
                    put(level, center - 4, floor + 3, z * side, Blocks.BOOKSHELF);
                    put(level, center + 4, floor + 1, z * side, Blocks.CRACKED_STONE_BRICKS);
                }
                put(level, center, floor + 1, 10 * side, Blocks.LECTERN);
            } else {
                beds(level, center - 3, floor + 1, 10 * side);
                beds(level, center + 1, floor + 1, 10 * side);
                put(level, center, floor + 1, 12 * side, Blocks.CRAFTING_TABLE);
                put(level, center, floor + 2, 12 * side, Blocks.LANTERN);
            }
        }
    }

    private static void beds(ServerLevel level, int x, int y, int z) {
        var bed = Blocks.CYAN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(new BlockPos(x, y, z), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(x + 1, y, z), bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
    }

    static void surfaceSilhouette(ServerLevel level, int floor) {
        // Над доком остаётся остов копра: четыре стойки, балки и два подвеса.
        for (int x : new int[]{-4, 4}) {
            for (int z : new int[]{-3, 4}) {
                for (int h = 1; h <= 7; h++) put(level, x, floor + h, z,
                    h == 1 || h == 6 ? Blocks.CUT_COPPER : Blocks.STRIPPED_DARK_OAK_LOG);
            }
            for (int z = -3; z <= 4; z++) put(level, x, floor + 7, z, Blocks.DARK_OAK_LOG);
        }
        for (int z : new int[]{-3, 4}) {
            for (int x = -4; x <= 4; x++) put(level, x, floor + 8, z, Blocks.DARK_OAK_LOG);
            put(level, 0, floor + 7, z, Blocks.CHAIN);
            put(level, 0, floor + 6, z, Blocks.LANTERN);
        }
        for (int i = 0; i < 2; i++) {
            int x = -14 + i * 3;
            for (int h = 1; h < 11 + i * 3; h++) {
                put(level, x, floor + h, -5, h % 4 == 0 ? Blocks.CUT_COPPER : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
        }
        // Обрушившаяся колокольня читается сквозь туман как ориентир восточного склада.
        int tower = 15;
        for (int h = 1; h <= 13; h++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = 3; z <= 6; z++) {
                    boolean edge = Math.abs(x) == 2 || z == 3 || z == 6;
                    boolean pillar = Math.abs(x) == 2 && (z == 3 || z == 6);
                    if (edge && (h < 8 || h == 12 || pillar)) put(level, tower + x, floor + h, z,
                        pillar ? Blocks.POLISHED_BASALT : Blocks.CRACKED_STONE_BRICKS);
                }
            }
        }
        put(level, tower, floor + 11, 4, Blocks.SHROOMLIGHT);
        put(level, tower, floor + 10, 4, Blocks.BELL);
        for (int h = 14; h <= 17; h++) put(level, tower, floor + h, 4, Blocks.OXIDIZED_CUT_COPPER);
    }

    private Settlement() {}
}
