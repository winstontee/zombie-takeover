package com.zombietakeover.world;

import com.zombietakeover.city.HousePlan;
import com.zombietakeover.city.Lot;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Furniture painted at world generation: everything without a block entity. Chests, barrels, smokers and beds
 * have block entities, so {@link com.zombietakeover.match.Furnisher} places those when the match starts.
 */
public final class HouseInterior {
    private HouseInterior() {}

    private static boolean at(int[] c, int lx, int dy, int lz) { return c[0] == lx && c[1] == dy && c[2] == lz; }

    public static @Nullable BlockState blockAt(Lot lot, int lx, int dy, int lz) {
        for (int[] s : HousePlan.stairSteps(lot)) {
            if (at(s, lx, dy, lz)) return Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        }
        if (lx == 5 && dy == 0 && lz == 4) return Blocks.CRAFTING_TABLE.defaultBlockState();
        if (lx == 7 && dy == 0 && lz == 4) return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
        if (lx == 6 && lz == 8) {
            if (dy == 0) return Blocks.OAK_FENCE.defaultBlockState();
            if (dy == 1) return Blocks.OAK_PRESSURE_PLATE.defaultBlockState();
        }
        // Chairs either side of the table, backs turned away from it.
        if (lx == 5 && dy == 0 && lz == 8) return Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        if (lx == 7 && dy == 0 && lz == 8) return Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        int[] shelf = HousePlan.bookshelf(lot);
        if (at(shelf, lx, dy, lz)) return Blocks.BOOKSHELF.defaultBlockState();
        if (at(shelf, lx, dy - 1, lz)) return Blocks.POTTED_POPPY.defaultBlockState();
        if (lx == 9 && lz == 9 && (dy == 3 || (dy == 7 && HousePlan.twoStorey(lot)))) {
            return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        }
        if (dy == 0 && lx >= 9 && lx <= 12 && lz >= 9 && lz <= 12) return Blocks.RED_CARPET.defaultBlockState();
        if (dy == 5 && HousePlan.twoStorey(lot) && lx >= 8 && lx <= 12 && lz >= 9 && lz <= 13) {
            return Blocks.LIGHT_BLUE_CARPET.defaultBlockState();
        }
        return null;
    }
}
