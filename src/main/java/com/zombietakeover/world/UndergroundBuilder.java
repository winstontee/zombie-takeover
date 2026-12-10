package com.zombietakeover.world;

import com.zombietakeover.city.Facing;
import com.zombietakeover.city.Underground;
import com.zombietakeover.city.Underground.Cell;
import com.zombietakeover.match.WarehouseStock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;

/** Carves a planned {@link Underground} into the world and stocks the warehouse. */
public final class UndergroundBuilder {
    /** Skip neighbour updates so ladders, trapdoors and water stay exactly as placed. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private UndergroundBuilder() {}

    /** Places every cell and fills the chests at once; returns how long it took in milliseconds. */
    public static long build(ServerLevel level, Underground plan, int survivors) {
        long start = System.nanoTime();
        Job job = new Job(plan, survivors);
        while (!job.step(level, Integer.MAX_VALUE)) { }
        return (System.nanoTime() - start) / 1_000_000L;
    }

    /**
     * A build spread over ticks, so the change-over never stalls the server: about 100k cells, a slice per tick
     * while the "city has fallen" screen shows. Cells already right are skipped, so rerunning after a restart
     * finishes the job without duplicating anything.
     */
    public static final class Job {
        public static final int CELLS_PER_TICK = 12_000;
        private final Underground plan;
        private final int survivors;
        private final long[] keys;
        private int next;
        private boolean stocked;

        public Job(Underground plan, int survivors) {
            this.plan = plan;
            this.survivors = survivors;
            this.keys = plan.cells().keySet().stream().mapToLong(Long::longValue).toArray();
        }

        public boolean done() { return stocked; }

        /** Places up to {@code budget} cells; stocks the chests once all are placed. Returns true when finished. */
        public boolean step(ServerLevel level, int budget) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int end = (int) Math.min(keys.length, (long) next + budget);
            for (; next < end; next++) {
                long key = keys[next];
                pos.set(BlockPos.getX(key), BlockPos.getY(key), BlockPos.getZ(key));
                BlockState state = stateFor(plan, key, plan.cells().get(key));
                if (level.getBlockState(pos) != state) level.setBlock(pos, state, FLAGS);
            }
            if (next < keys.length || stocked) return stocked;
            stock(level, plan, survivors);
            stocked = true;
            return true;
        }
    }

    private static void stock(ServerLevel level, Underground plan, int survivors) {
        List<List<ItemStack>> stock = WarehouseStock.fill(level.random, survivors);
        List<int[]> chests = plan.chests();
        for (int i = 0; i < stock.size() && i < chests.size(); i++) {
            int[] c = chests.get(i);
            if (level.getBlockEntity(new BlockPos(c[0], c[1], c[2])) instanceof ChestBlockEntity chest) {
                chest.clearContent();
                List<ItemStack> items = stock.get(i);
                for (int s = 0; s < items.size() && s < chest.getContainerSize(); s++) chest.setItem(s, items.get(s));
            }
        }
    }

    private static BlockState stateFor(Underground plan, long key, Cell cell) {
        int h = Math.floorMod((int) (key ^ (key >>> 21) ^ (key >>> 42)) * 0x9E3779B1, 100);
        Direction dir = direction(plan.ladderFacing(key));
        return switch (cell) {
            case AIR -> Blocks.CAVE_AIR.defaultBlockState();
            case FLOOR -> (h < 20 ? Blocks.MOSSY_STONE_BRICKS : h < 30 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
            case WALL -> (h < 15 ? Blocks.MOSSY_STONE_BRICKS : h < 25 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
            case WATER -> Blocks.WATER.defaultBlockState();
            case LIGHT -> Blocks.SHROOMLIGHT.defaultBlockState();
            case LADDER -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, dir);
            case HATCH -> Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
            case MANHOLE -> Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
            case CHEST -> Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, dir);
            case STAIR -> Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir);
            case BED -> {
                Facing f = plan.ladderFacing(key);
                long ahead = BlockPos.asLong(BlockPos.getX(key) + f.dx(), BlockPos.getY(key), BlockPos.getZ(key) + f.dz());
                BedPart part = plan.cells().get(ahead) == Cell.BED ? BedPart.FOOT : BedPart.HEAD;
                yield Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, dir).setValue(BedBlock.PART, part);
            }
        };
    }

    private static Direction direction(Facing f) {
        if (f == null) return Direction.NORTH;
        return switch (f) {
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case EAST -> Direction.EAST;
            case WEST -> Direction.WEST;
        };
    }
}
