package com.zombietakeover.city;

import java.util.ArrayList;
import java.util.List;

/**
 * Where things go inside a house lot. All cells are lot-relative {lx, dy, lz}: lx/lz from the lot's min corner,
 * dy from the street floor (dy 0 = first air layer). The walls run along lx/lz 3 and 16, the door is on the north
 * wall at lx 9..10, the upper floor (two-storey houses) is the block layer dy 4, so upstairs air starts at dy 5.
 */
public final class HousePlan {
    private static final int[][] STAIRS = {{15, 0, 12}, {15, 1, 11}, {15, 2, 10}, {15, 3, 9}, {15, 4, 8}};
    private static final int[] SMOKER = {4, 0, 4};
    private static final int[] BARREL = {6, 0, 4};
    private static final int[][] KITCHEN = {
            {5, 0, 4},  // crafting table
            {7, 0, 4},  // cauldron sink
            {5, 0, 8},  // chair
            {6, 0, 8},  // table
            {7, 0, 8},  // chair
    };
    private static final int[] KITCHEN_CHEST = {4, 0, 6};
    private static final int[] BEDROOM_CHEST = {4, 5, 15};

    private HousePlan() {}

    public static int stories(Lot lot) { return Math.floorMod(lot.index() * 7, 5) < 3 ? 2 : 1; }

    public static boolean twoStorey(Lot lot) { return stories(lot) == 2; }

    public static int roof(Lot lot) { return stories(lot) * 4; }

    /** Oak stair steps along the east wall, all facing north (climbing northward). */
    public static List<int[]> stairSteps(Lot lot) {
        return twoStorey(lot) ? List.of(STAIRS) : List.of();
    }

    /** The {lx, lz} column of the ladder up the outside of the north wall, from the street to the roof. */
    public static int[] roofLadder() { return new int[]{13, 2}; }

    /** Where to stand before climbing: one cell south of the bottom step. */
    public static int[] stairFoot() { return new int[]{15, 0, 13}; }

    /** Cells of the upper floor (dy 4) left open above the lower stair steps. */
    public static boolean isStairHole(Lot lot, int lx, int lz) {
        return twoStorey(lot) && lx == 15 && lz >= 9 && lz <= 12;
    }

    public static List<int[]> chestSpots(Lot lot) {
        return twoStorey(lot) ? List.of(KITCHEN_CHEST, BEDROOM_CHEST) : List.of(KITCHEN_CHEST);
    }

    public static int[] kitchenBarrel() { return BARREL; }

    public static int[] smoker() { return SMOKER; }

    /** The bed's foot then head cell; the head points south. */
    public static int[][] bed(Lot lot) {
        return twoStorey(lot) ? new int[][]{{6, 5, 14}, {6, 5, 15}} : new int[][]{{14, 0, 14}, {14, 0, 15}};
    }

    public static int[] bookshelf(Lot lot) { return twoStorey(lot) ? new int[]{4, 5, 12} : new int[]{15, 0, 12}; }

    /** Furniture cells, ground floor first. */
    public static List<int[]> kitchenFurniture() { return List.of(KITCHEN); }

    /** Every cell a person can't walk through: furniture, containers, the bed and the stairs. */
    public static List<int[]> solidFurniture(Lot lot) {
        List<int[]> cells = new ArrayList<>();
        cells.add(SMOKER);
        cells.add(BARREL);
        cells.addAll(List.of(KITCHEN));
        cells.addAll(chestSpots(lot));
        cells.addAll(List.of(bed(lot)));
        cells.add(bookshelf(lot));
        cells.addAll(stairSteps(lot));
        return cells;
    }

    /** Where residents can stand when the match starts. */
    public static List<int[]> indoorSpots(Lot lot) {
        List<int[]> spots = new ArrayList<>();
        for (int lx = 9; lx <= 12; lx++) for (int lz = 6; lz <= 11; lz++) spots.add(new int[]{lx, 0, lz});
        if (twoStorey(lot)) {
            for (int lx = 8; lx <= 12; lx++) for (int lz = 9; lz <= 13; lz++) spots.add(new int[]{lx, 5, lz});
        }
        return spots;
    }
}
