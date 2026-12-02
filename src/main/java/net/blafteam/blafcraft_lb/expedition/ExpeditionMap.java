package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.Heightmap;

/** Координаты относятся только к измерению сезона. Y обозначает высоту пола. */
public final class ExpeditionMap {
    public static final int SANCTUARY = 23;
    public static final int LOWER_CITY = -24;
    public static final int BEDROCK = -61;
    public static final BlockPos BLOOM = new BlockPos(6, BEDROCK + 1, 0);
    public static final int WEST_WORKS = -19;
    public static final int EAST_DEPOT = 19;

    static int chooseSurface(ServerLevel level) {
        return Math.max(66, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0));
    }

    static void build(ServerLevel level, int surface) {
        gallery(level, SANCTUARY, false);
        gallery(level, LOWER_CITY, true);
        gallery(level, BEDROCK, true);
        Settlement.wings(level, SANCTUARY, false);
        Settlement.wings(level, LOWER_CITY, true);
        put(level, BLOOM.below(), Blocks.BEDROCK);

        // Узкая шахта объединяет три галереи. Решётка и цепи видны со всех площадок.
        for (int y = BEDROCK + 1; y < surface; y++) {
            for (int x = -2; x <= 2; x++) {
                put(level, x, y, 5, x == -2 || x == 2 ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
                put(level, x, y, 6, x == 0 ? Blocks.CHAIN : Blocks.DEEPSLATE_TILES);
            }
        }
        surfaceRoad(level, surface);
        ruin(level, WEST_WORKS, surface, true);
        ruin(level, EAST_DEPOT, surface, false);
        Settlement.surfaceSilhouette(level, surface);
        for (int y : new int[]{surface, SANCTUARY, LOWER_CITY, BEDROCK}) {
            put(level, 0, y + 1, 2, Content.LIFT.get());
            put(level, -2, y + 1, 3, Blocks.COPPER_BULB);
            put(level, 2, y + 1, 3, Blocks.LANTERN);
        }
    }

    private static void gallery(ServerLevel level, int floor, boolean deep) {
        // Внутренний проход с аркадой, двумя боковыми нефами и жилыми нишами.
        for (int x = -13; x <= 13; x++) {
            for (int z = -6; z <= 6; z++) {
                boolean wall = Math.abs(x) == 13 || Math.abs(z) == 6;
                put(level, x, floor, z, Math.abs(z) <= 1 ? Blocks.POLISHED_ANDESITE : Blocks.DEEPSLATE_TILES);
                for (int h = 1; h <= 7; h++) {
                    put(level, x, floor + h, z, wall || h == 7 ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
                }
            }
        }
        for (int x = -10; x <= 10; x += 5) {
            for (int side : new int[]{-1, 1}) {
                for (int h = 1; h <= 6; h++) put(level, x, floor + h, side * 4, Blocks.POLISHED_BASALT);
                put(level, x, floor + 6, side * 3, Blocks.CUT_COPPER);
                put(level, x, floor + 5, side * 3, deep ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
                put(level, x, floor + 1, side * 5, Content.VEIN.get());
            }
            for (int z = -3; z <= 3; z++) put(level, x, floor + 6, z, Blocks.DARK_OAK_LOG);
        }
        for (int x : new int[]{-12, -6, 6, 12}) {
            put(level, x, floor + 1, -4, Content.CLUSTER.get());
            if (deep) put(level, x, floor + 1, 4, Content.CLUSTER.get());
        }
        for (int x : new int[]{-11, 9}) {
            put(level, x, floor + 1, -3, Blocks.CRAFTING_TABLE);
            put(level, x + 1, floor + 1, -3, Blocks.FURNACE);
            put(level, x, floor + 2, -3, deep ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
            put(level, x, floor + 1, 3, Blocks.DARK_OAK_STAIRS);
        }
        if (floor == LOWER_CITY) {
            // Руины нижнего города: зал гильдии с витражами и разрушенным балконом.
            for (int x = -11; x < 12; x++) {
                if (x % 4 != 0) put(level, x, floor + 4, -5, Blocks.CRACKED_DEEPSLATE_BRICKS);
                if (x % 3 == 0) put(level, x, floor + 3, -6, Blocks.SEA_LANTERN);
                put(level, x, floor + 3, -5, Blocks.CYAN_STAINED_GLASS_PANE);
            }
        }
        if (floor == SANCTUARY) {
            for (int x : new int[]{-8, -3, 3, 8}) {
                // Жилые ниши выходят в центральный неф; за верстаком видны окна мастерской.
                put(level, x, floor + 3, -6, Blocks.SHROOMLIGHT);
                put(level, x, floor + 3, -5, Blocks.ORANGE_STAINED_GLASS_PANE);
                put(level, x, floor + 1, 5, Blocks.BOOKSHELF);
                put(level, x + 1, floor + 1, 5, Blocks.DARK_OAK_PLANKS);
                put(level, x + 1, floor + 2, 5, Blocks.FLOWER_POT);
            }
            BlockPos store = new BlockPos(-7, floor + 1, 2);
            put(level, store, Blocks.BARREL);
            if (level.getBlockEntity(store) instanceof BarrelBlockEntity barrel) {
                barrel.setItem(0, new ItemStack(Items.STONE_PICKAXE));
                barrel.setItem(1, new ItemStack(Items.IRON_INGOT, 8));
                barrel.setItem(2, new ItemStack(Items.COPPER_INGOT, 16));
                barrel.setItem(3, new ItemStack(Items.BREAD, 12));
            }
        }
    }

    private static void surfaceRoad(ServerLevel level, int floor) {
        for (int x = WEST_WORKS - 5; x <= EAST_DEPOT + 5; x++) {
            for (int z = -6; z <= 6; z++) {
                for (int h = 1; h <= 8; h++) put(level, x, floor + h, z, Blocks.AIR);
                put(level, x, floor, z, Math.abs(z) == 3 ? Blocks.POLISHED_ANDESITE :
                    (x + z) % 5 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.COBBLED_DEEPSLATE);
                put(level, x, floor - 1, z, Blocks.STONE_BRICKS);
                // У края мостовой видны быки каменной эстакады, если дорога проходит над низиной.
                if (Math.floorMod(x, 6) < 2 && Math.abs(z) == 5) {
                    for (int y = floor - 2; y >= level.getMinBuildHeight()
                            && !level.getBlockState(new BlockPos(x, y, z)).isSolidRender(level, new BlockPos(x, y, z)); y--) {
                        put(level, x, y, z, Blocks.MOSSY_STONE_BRICKS);
                    }
                }
            }
            if (x % 8 == 0) {
                for (int h = 1; h <= 3; h++) put(level, x, floor + h, -4, Blocks.DARK_OAK_FENCE);
                put(level, x, floor + 4, -4, Blocks.LANTERN);
            }
        }
    }

    private static void ruin(ServerLevel level, int center, int floor, boolean workshop) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int z = -5; z <= 5; z++) {
                boolean corner = Math.abs(dx) == 4 && Math.abs(z) == 5;
                boolean wall = Math.abs(z) == 5 || Math.abs(dx) == 4 && Math.abs(z) >= 2;
                if (!wall) continue;
                int height = corner ? 6 : 2 + Math.floorMod(dx * 3 + z, 3);
                for (int h = 1; h <= height; h++) {
                    if (!corner && h == 2 && dx % 3 == 0) continue;
                    put(level, center + dx, floor + h, z, corner ? Blocks.DARK_OAK_LOG : Blocks.CRACKED_STONE_BRICKS);
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) put(level, center + dx, floor + 6, 5, Blocks.DARK_OAK_LOG);
        put(level, center + 3, floor + 1, 3, workshop ? Content.MILL.get() : Blocks.ANVIL);
        put(level, center - 3, floor + 1, -3, Blocks.CUT_COPPER);
        put(level, center - 3, floor + 2, -3, Blocks.CHAIN);
        BlockPos cache = new BlockPos(center, floor + 1, 2);
        put(level, cache, Blocks.BARREL);
        if (level.getBlockEntity(cache) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Content.GEAR.get(), 12));
            barrel.setItem(1, new ItemStack(Items.COPPER_INGOT, 24));
            barrel.setItem(2, new ItemStack(Items.IRON_INGOT, 16));
            barrel.setItem(3, new ItemStack(Content.CRYSTAL.get(), 8));
            if (workshop) barrel.setItem(4, Content.MILL.toStack());
        }
        if (!workshop) {
            BlockPos nest = new BlockPos(center + 3, floor + 1, -4);
            put(level, nest, Blocks.SPAWNER);
            if (level.getBlockEntity(nest) instanceof SpawnerBlockEntity spawner) {
                spawner.setEntityId(EntityType.HUSK, level.getRandom());
            }
        }
    }

    static void growBloom(ServerLevel level) {
        put(level, BLOOM, Content.BLOOM.get());
    }

    static void fracture(ServerLevel level) {
        for (int x = 4; x <= 10; x++) {
            put(level, x, BEDROCK, Math.floorMod(x, 3) == 0 ? 0 : 1, Content.FISSURE.get());
        }
    }

    static void put(ServerLevel level, int x, int y, int z, Block block) {
        put(level, new BlockPos(x, y, z), block);
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private ExpeditionMap() {}
}
