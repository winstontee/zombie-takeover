package com.zombietakeover.match;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.HousePlan;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.world.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;

/**
 * Places the furniture that has block entities (chests, barrels, smokers, beds) when a match starts, and knows
 * where every lootable container in the city is.
 */
public final class Furnisher {
    public static final ResourceKey<LootTable> KITCHEN = table("kitchen");
    public static final ResourceKey<LootTable> BEDROOM = table("bedroom");
    public static final ResourceKey<LootTable> MARKET = table("market");
    public static final ResourceKey<LootTable> ARMORY = table("guard_post");
    /** Place without neighbour shape updates, so a bed's foot isn't removed before its head exists. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private Furnisher() {}

    private static ResourceKey<LootTable> table(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ZombieTakeover.id("chests/" + name));
    }

    /** A lot-relative {lx, dy, lz} cell as a world position. */
    public static BlockPos at(Lot lot, int[] cell) {
        return com.zombietakeover.world.LotRotation.at(lot, cell);
    }

    public static BlockPos towerChest(Lot post) { return at(post, new int[]{11, 0, 11}); }

    public static BlockPos marketChest(Lot market) { return at(market, new int[]{10, 0, 2}); }

    /** Every lootable container: house chests and kitchen barrels, market chests, guard tower chests. */
    public static List<BlockPos> chestPositions(CityLayout layout) {
        List<BlockPos> out = new ArrayList<>();
        for (Lot lot : layout.lots()) {
            switch (lot.type()) {
                case HOUSE -> {
                    for (int[] c : HousePlan.chestSpots(lot)) out.add(at(lot, c));
                    out.add(at(lot, HousePlan.kitchenBarrel()));
                }
                case MARKET -> out.add(marketChest(lot));
                case GUARD_POST -> out.add(towerChest(lot));
                default -> { }
            }
        }
        return out;
    }

    public static void furnish(ServerLevel level, CityLayout layout, RandomSource rng) {
        List<BlockPos> bedrooms = new ArrayList<>();
        for (Lot lot : layout.lots()) {
            switch (lot.type()) {
                case HOUSE -> {
                    furnishHouse(level, lot, rng);
                    List<int[]> chests = HousePlan.chestSpots(lot);
                    if (chests.size() > 1) bedrooms.add(at(lot, chests.get(1)));
                }
                case MARKET -> container(level, marketChest(lot), chest(lot, Direction.NORTH), MARKET, rng);
                case GUARD_POST -> container(level, towerChest(lot), chest(lot, Direction.NORTH), ARMORY, rng);
                default -> { }
            }
        }
        hideAntidotes(level, bedrooms, com.zombietakeover.Config.ANTIDOTES_PER_CITY.get(), rng);
    }

    /** Puts one antidote in each of {@code n} random bedroom chests (their loot is rolled now to make room). */
    private static void hideAntidotes(ServerLevel level, List<BlockPos> bedrooms, int n, RandomSource rng) {
        List<BlockPos> pick = new ArrayList<>(bedrooms);
        net.minecraft.Util.shuffle(pick, rng);
        for (BlockPos pos : pick.subList(0, Math.min(n, pick.size()))) {
            if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity c)) continue;
            c.unpackLootTable(null);
            for (int i = 0; i < c.getContainerSize(); i++) {
                if (c.getItem(i).isEmpty()) {
                    c.setItem(i, new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.ANTIDOTE.get()));
                    break;
                }
            }
            c.setChanged();
        }
    }

    private static void furnishHouse(ServerLevel level, Lot lot, RandomSource rng) {
        List<int[]> chests = HousePlan.chestSpots(lot);
        container(level, at(lot, chests.get(0)), chest(lot, Direction.EAST), KITCHEN, rng);
        if (chests.size() > 1) container(level, at(lot, chests.get(1)), chest(lot, Direction.EAST), BEDROOM, rng);
        container(level, at(lot, HousePlan.kitchenBarrel()), Blocks.BARREL.defaultBlockState(), KITCHEN, rng);
        level.setBlock(at(lot, HousePlan.smoker()), Blocks.SMOKER.defaultBlockState().setValue(FurnaceBlock.FACING, com.zombietakeover.world.LotRotation.rotate(lot, Direction.SOUTH)), FLAGS);
        int[][] bed = HousePlan.bed(lot);
        BlockState base = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, com.zombietakeover.world.LotRotation.rotate(lot, Direction.SOUTH));
        level.setBlock(at(lot, bed[1]), base.setValue(BedBlock.PART, BedPart.HEAD), FLAGS);
        level.setBlock(at(lot, bed[0]), base.setValue(BedBlock.PART, BedPart.FOOT), FLAGS);
    }

    /** A chest facing {@code localFacing} in the lot's own (door-north) frame. */
    private static BlockState chest(Lot lot, Direction localFacing) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, com.zombietakeover.world.LotRotation.rotate(lot, localFacing));
    }

    private static void container(ServerLevel level, BlockPos pos, BlockState state, ResourceKey<LootTable> loot, RandomSource rng) {
        level.setBlock(pos, state, FLAGS);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity c) c.setLootTable(loot, rng.nextLong());
    }

    /** True for a house lot cell inside the walls. */
    public static boolean insideHouse(Lot lot, double x, double z) {
        if (lot.type() != LotType.HOUSE) return false;
        int[] l = lot.toLocal((int) Math.floor(x), (int) Math.floor(z));
        return l[0] >= 4 && l[0] < 16 && l[1] >= 4 && l[1] < 16;
    }
}
