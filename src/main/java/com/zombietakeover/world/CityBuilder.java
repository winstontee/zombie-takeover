package com.zombietakeover.world;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.HousePlan;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.Tile;
import com.zombietakeover.registry.ModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What block sits at a world column and height in the city. {@code dy} is relative to the street floor:
 * dy = -1 is the ground surface layer, dy = 0 is the first air layer above it.
 * Returns null to leave the flat-world block (grass, or air above it) alone.
 */
public final class CityBuilder {
    /** First air layer above the ground (see the world preset's layers). */
    public static final int FLOOR_Y = CityLayout.FLOOR_Y;
    public static final int MAX_HEIGHT = 12;
    public static final int WALL_HEIGHT = 8;

    private static final Block[] HOUSE_WALLS = {
            Blocks.OAK_PLANKS, Blocks.BIRCH_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.SANDSTONE
    };
    private static final Block[] AWNINGS = {
            Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.LIME_WOOL, Blocks.WHITE_WOOL
    };

    private CityBuilder() {}

    public static BlockState blockAt(CityLayout layout, int x, int dy, int z) {
        if (layout.isWall(x, z)) {
            return dy >= 0 && dy < WALL_HEIGHT ? (dy == WALL_HEIGHT - 1 ? Blocks.STONE_BRICK_WALL : Blocks.STONE_BRICKS).defaultBlockState() : null;
        }
        if (layout.isGate(x, z)) {
            // Closed portcullis: keeps fleeing people inside the force-loaded city (refugees spawn inside).
            if (dy == -1) return Blocks.GRAY_CONCRETE.defaultBlockState();
            if (dy >= 0 && dy <= 4) return Blocks.IRON_BARS.defaultBlockState();
            return dy < WALL_HEIGHT ? Blocks.STONE_BRICKS.defaultBlockState() : null;
        }
        if (!layout.inside(x, z)) return null;
        Lot lot = layout.lotAt(x, z);
        if (lot == null) {
            // The antidote gun stands on a smooth stone pad at the crossing between the four plaza lots.
            if (dy == -1 && Math.abs(x) <= 1 && Math.abs(z) <= 1) return Blocks.SMOOTH_STONE.defaultBlockState();
            return street(layout.tileAt(x, z), x, dy, z);
        }
        int[] local = lot.toLocal(x, z);
        int lx = local[0], lz = local[1];
        BlockState state;
        if (lot.type() == com.zombietakeover.city.LotType.HOUSE) {
            state = house(lot, lx, dy, lz);
        } else {
            Block b = switch (lot.type()) {
                case HOUSE -> null;
                case MARKET -> market(lot, lx, dy, lz);
                case DEPOT -> depot(lot, lx, dy, lz);
                case GUARD_POST -> guardPost(lx, dy, lz);
                case PLAZA -> plaza(lx, dy, lz);
            };
            if (b == null) return null;
            state = b instanceof LeavesBlock ? b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : b.defaultBlockState();
        }
        // Plans are drawn with the door on the local north side; turn them to face the lot's street.
        return state == null ? null : LotRotation.rotate(lot, state);
    }

    /** Open ground between the buildings: paved by kind, yards left as grass with the odd bush. */
    private static BlockState street(Tile tile, int x, int dy, int z) {
        if (tile == Tile.YARD) {
            return dy == 0 && Math.floorMod(x * 31 + z * 17 + (x * z) % 7, 23) == 0
                    ? Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : null;
        }
        if (dy != -1) return null;
        return switch (tile) {
            case SIDEWALK -> Blocks.SMOOTH_STONE.defaultBlockState();
            case ALLEY -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            default -> Blocks.GRAY_CONCRETE.defaultBlockState();
        };
    }

    private static BlockState house(Lot lot, int lx, int dy, int lz) {
        int lo = 3, hi = 16;
        boolean inFoot = lx >= lo && lx <= hi && lz >= lo && lz <= hi;
        int[] ladder = HousePlan.roofLadder();
        if (lx == ladder[0] && lz == ladder[1] && dy >= 0 && dy <= HousePlan.roof(lot)) {
            return Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.NORTH);
        }
        if (!inFoot) return dy == -1 && (lz == 0 || lz == 19 || lx == 0 || lx == 19) ? Blocks.STONE_SLAB.defaultBlockState() : null;
        int roof = HousePlan.roof(lot);
        boolean edge = lx == lo || lx == hi || lz == lo || lz == hi;
        boolean corner = (lx == lo || lx == hi) && (lz == lo || lz == hi);
        if (dy == -1) return Blocks.OAK_PLANKS.defaultBlockState();
        if (dy == roof) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        if (dy > roof) return null;
        if (dy == 4 && HousePlan.twoStorey(lot)) { // upper floor, open above the stairs
            if (!edge && HousePlan.isStairHole(lot, lx, lz)) return null;
            if (!edge) {
                BlockState step = HouseInterior.blockAt(lot, lx, dy, lz);
                if (step != null) return step;
            }
            return Blocks.SPRUCE_PLANKS.defaultBlockState();
        }
        if (!edge) return HouseInterior.blockAt(lot, lx, dy, lz);
        if (corner) return Blocks.STRIPPED_OAK_LOG.defaultBlockState();
        int floorDy = dy % 4;
        // Door on the road-facing (north) side.
        if (lz == lo && (lx == 9 || lx == 10) && dy <= 1) return null;
        if (floorDy == 2 && (lx + lz) % 3 == 0) return Blocks.GLASS_PANE.defaultBlockState();
        return HOUSE_WALLS[Math.floorMod(lot.index() * 31, HOUSE_WALLS.length)].defaultBlockState();
    }

    private static Block market(Lot lot, int lx, int dy, int lz) {
        if (dy == -1) return (lx + lz) % 2 == 0 ? Blocks.TERRACOTTA : Blocks.ORANGE_TERRACOTTA;
        for (int[] c : CityLayout.cratesLocal(lot)) {
            int ddx = lx - c[0], ddz = lz - c[1];
            if (ddx == 0 && ddz == 0 && dy == 0) return ModBlocks.FOOD_CRATE.get();
            if (Math.abs(ddx) <= 2 && Math.abs(ddz) <= 2) {
                boolean post = Math.abs(ddx) == 2 && Math.abs(ddz) == 2;
                if (post && dy >= 0 && dy <= 2) return Blocks.OAK_FENCE;
                if (dy == 3) return AWNINGS[Math.floorMod(c[0] * 7 + c[1] * 13 + lot.index() * 5, AWNINGS.length)];
                if (dy == 0 && Math.abs(ddx) <= 1 && Math.abs(ddz) <= 1 && !(ddx == 0 && ddz == 0) && ddz != -1) {
                    return Blocks.BARREL; // stall counter, open toward the north
                }
            }
        }
        return null;
    }

    private static Block depot(Lot lot, int lx, int dy, int lz) {
        if (dy == -1) return Blocks.POLISHED_ANDESITE;
        boolean fence = lx == 1 || lx == 18 || lz == 1 || lz == 18;
        boolean inFence = lx >= 1 && lx <= 18 && lz >= 1 && lz <= 18;
        if (fence && inFence && dy >= 0 && dy <= 2) {
            if (lz == 1 && lx >= 8 && lx <= 11) return null; // gate
            return dy == 2 ? Blocks.IRON_BARS : Blocks.GREEN_CONCRETE;
        }
        for (int[] c : CityLayout.cratesLocal(lot)) {
            if (lx == c[0] && lz == c[1] && dy == 0) return ModBlocks.AMMO_CRATE.get();
        }
        // Sandbag nests at the inner corners.
        boolean nest = (lx == 2 || lx == 17) && (lz == 2 || lz == 17);
        if (nest && dy == 0) return Blocks.YELLOW_CONCRETE_POWDER;
        return null;
    }

    private static Block guardPost(int lx, int dy, int lz) {
        int lo = 7, hi = 12;
        boolean inFoot = lx >= lo && lx <= hi && lz >= lo && lz <= hi;
        if (dy == -1) return inFoot ? Blocks.COBBLESTONE : null;
        if (!inFoot) return null;
        boolean edge = lx == lo || lx == hi || lz == lo || lz == hi;
        if (dy == 8) return Blocks.SPRUCE_PLANKS;
        if (dy == 9) return edge ? Blocks.COBBLESTONE_WALL : null;
        if (dy > 9 || !edge) return null;
        if (lz == lo && (lx == 9 || lx == 10) && dy <= 1) return null; // doorway
        if (dy == 5 && (lx == 9 || lz == 9)) return null; // arrow slits
        return Blocks.COBBLESTONE;
    }

    private static Block plaza(int lx, int dy, int lz) {
        if (dy == -1) return (lx / 4 + lz / 4) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE;
        // A tree-and-bench planter in the middle of each plaza lot.
        boolean planter = lx >= 8 && lx <= 11 && lz >= 8 && lz <= 11;
        if (!planter) return null;
        boolean centre = (lx == 9 || lx == 10) && (lz == 9 || lz == 10);
        if (dy == 0) return centre ? Blocks.MOSS_BLOCK : Blocks.STONE_BRICK_SLAB;
        if (centre && dy >= 1 && dy <= 3) return lx == 9 && lz == 9 ? Blocks.OAK_LOG : null;
        if (dy >= 4 && dy <= 5 && lx >= 8 && lx <= 11) return Blocks.OAK_LEAVES;
        return null;
    }
}
