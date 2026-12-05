package com.zombietakeover.city;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HousePlanTest {
    private static final CityLayout LAYOUT = CityLayout.generate(42L, 3, 4);

    private static List<Lot> houses() {
        return LAYOUT.lots().stream().filter(l -> l.type() == LotType.HOUSE).toList();
    }

    private static Lot house(boolean twoStorey) {
        return houses().stream().filter(l -> HousePlan.twoStorey(l) == twoStorey).findFirst().orElseThrow();
    }

    private static String key(int[] c) { return c[0] + "," + c[1] + "," + c[2]; }

    @Test
    void aboutSixtyPercentTwoStorey() {
        long two = houses().stream().filter(HousePlan::twoStorey).count();
        double share = (double) two / houses().size();
        assertTrue(share >= 0.5 && share <= 0.7, "two-storey share " + share);
        for (Lot l : houses()) assertEquals(HousePlan.stories(l) * 4, HousePlan.roof(l));
    }

    @Test
    void stairsClimbOneBlockPerStep() {
        List<int[]> steps = HousePlan.stairSteps(house(true));
        assertEquals(5, steps.size());
        for (int i = 1; i < steps.size(); i++) {
            assertEquals(steps.get(i - 1)[1] + 1, steps.get(i)[1], "rise");
            assertEquals(steps.get(i - 1)[2] - 1, steps.get(i)[2], "north by one");
            assertEquals(15, steps.get(i)[0]);
        }
        assertEquals(4, steps.get(steps.size() - 1)[1]);
        int[] foot = HousePlan.stairFoot();
        assertArrayEquals(new int[]{15, 0, steps.get(0)[2] + 1}, foot, "foot is just south of the bottom step");
        assertTrue(HousePlan.stairSteps(house(false)).isEmpty());
    }

    @Test
    void stairHoleAboveLowerSteps() {
        Lot two = house(true);
        for (int lz = 9; lz <= 12; lz++) assertTrue(HousePlan.isStairHole(two, 15, lz), "hole at lz " + lz);
        assertFalse(HousePlan.isStairHole(two, 15, 8), "top step sits in the floor layer");
        assertFalse(HousePlan.isStairHole(two, 14, 10));
        assertFalse(HousePlan.isStairHole(house(false), 15, 10));
    }

    @Test
    void chestAndFurnitureCellsDontOverlap() {
        for (boolean two : new boolean[]{true, false}) {
            Lot lot = house(two);
            List<int[]> cells = HousePlan.solidFurniture(lot);
            Set<String> seen = new HashSet<>();
            for (int[] c : cells) assertTrue(seen.add(key(c)), "overlap at " + key(c) + " two=" + two);
            for (int[] c : HousePlan.chestSpots(lot)) assertTrue(seen.contains(key(c)), "chest listed as furniture");
            assertTrue(seen.contains(key(HousePlan.kitchenBarrel())));
            assertTrue(seen.contains(key(HousePlan.smoker())));
            for (int[] b : HousePlan.bed(lot)) assertTrue(seen.contains(key(b)));
        }
    }

    @Test
    void chestSpotsPerStorey() {
        assertEquals(1, HousePlan.chestSpots(house(false)).size());
        List<int[]> two = HousePlan.chestSpots(house(true));
        assertEquals(2, two.size());
        assertEquals(0, two.get(0)[1]);
        assertEquals(5, two.get(1)[1]);
    }

    @Test
    void doorwayAndPathStayClear() {
        for (boolean two : new boolean[]{true, false}) {
            for (int[] c : HousePlan.solidFurniture(house(two))) {
                if (c[1] != 0) continue;
                boolean doorway = c[0] >= 8 && c[0] <= 11 && c[2] >= 4 && c[2] <= 5;
                boolean hall = c[0] >= 9 && c[0] <= 12 && c[2] >= 6 && c[2] <= 11;
                assertFalse(doorway || hall, "furniture blocks the path at " + key(c));
            }
        }
    }

    @Test
    void indoorSpotsAreInsideTheFootprintAndFree() {
        for (boolean two : new boolean[]{true, false}) {
            Lot lot = house(two);
            Set<String> solid = new HashSet<>();
            for (int[] c : HousePlan.solidFurniture(lot)) solid.add(key(c));
            List<int[]> spots = new ArrayList<>(HousePlan.indoorSpots(lot));
            assertFalse(spots.isEmpty());
            boolean upstairs = false;
            for (int[] s : spots) {
                assertTrue(s[0] >= 4 && s[0] <= 15 && s[2] >= 4 && s[2] <= 15, "outside footprint " + key(s));
                assertFalse(solid.contains(key(s)), "spot inside furniture " + key(s));
                assertFalse(HousePlan.isStairHole(lot, s[0], s[2]) && s[1] == 5, "spot over the stair hole");
                if (s[1] == 5) upstairs = true;
            }
            assertEquals(two, upstairs);
        }
    }
}
