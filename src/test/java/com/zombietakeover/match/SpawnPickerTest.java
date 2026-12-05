package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SpawnPickerTest {
    private static List<int[]> grid() {
        List<int[]> spots = new ArrayList<>();
        for (int x = -100; x <= 100; x += 4) for (int z = -100; z <= 100; z += 4) spots.add(new int[]{x, z});
        return spots;
    }

    private static double dist(int[] s, double[] p) { return Math.hypot(s[0] - p[0], s[1] - p[1]); }

    @Test
    void picksOnlyQualifyingSpots() {
        Random rng = new Random(1);
        List<double[]> players = List.of(new double[]{0, 0});
        List<double[]> enemies = List.of(new double[]{60, 60});
        for (int i = 0; i < 1000; i++) {
            int[] s = SpawnPicker.pick(grid(), players, enemies, 40, 16, rng);
            assertTrue(dist(s, players.get(0)) >= 40, "too close to the player");
            assertTrue(dist(s, enemies.get(0)) >= 16, "too close to an enemy");
        }
    }

    @Test
    void picksVary() {
        Random rng = new Random(2);
        int[] first = SpawnPicker.pick(grid(), List.of(), List.of(), 40, 16, rng);
        boolean differs = false;
        for (int i = 0; i < 20 && !differs; i++) {
            int[] s = SpawnPicker.pick(grid(), List.of(), List.of(), 40, 16, rng);
            differs = s[0] != first[0] || s[1] != first[1];
        }
        assertTrue(differs, "spawns should be random, not fixed");
    }

    @Test
    void fallsBackToFarthestSpot() {
        List<int[]> spots = List.of(new int[]{0, 0}, new int[]{10, 0}, new int[]{30, 0});
        List<double[]> players = List.of(new double[]{0, 0}, new double[]{10, 0});
        int[] s = SpawnPicker.pick(spots, players, List.of(new double[]{25, 0}), 40, 16, new Random(3));
        assertArrayEquals(new int[]{30, 0}, s, "no spot qualifies, so take the one farthest from everyone");
    }

    @Test
    void emptyCrowdIsAnySpot() {
        List<int[]> spots = List.of(new int[]{5, 7});
        assertArrayEquals(new int[]{5, 7}, SpawnPicker.pick(spots, List.of(), List.of(), 40, 16, new Random(4)));
    }

    @Test
    void noSpotsIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> SpawnPicker.pick(List.of(), List.of(), List.of(), 40, 16, new Random(5)));
    }
}
