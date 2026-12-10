package com.zombietakeover.city;

import static org.junit.jupiter.api.Assertions.*;

import com.zombietakeover.city.Underground.Cell;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UndergroundTest {
    private static final long[] SEEDS = {1, 7, 19, 42, 1234567};

    private static Underground plan(long seed) {
        return Underground.plan(CityLayout.generate(seed, 3, 4), seed);
    }

    @Test
    void bunkerIsUnderAHouse() {
        for (long seed : SEEDS) {
            Underground u = plan(seed);
            assertEquals(LotType.HOUSE, u.bunkerLot().type(), "seed " + seed);
            int[] s = u.bunkerSpawn();
            assertTrue(u.bunkerLot().contains(s[0], s[2]), "spawn under the house, seed " + seed);
            assertEquals(Underground.TUNNEL_Y, s[1]);
            assertEquals(Cell.AIR, u.cells().get(Underground.key(s[0], s[1], s[2])));
        }
    }

    @Test
    void warehouseIsFarFromBunker() {
        for (long seed : SEEDS) {
            Underground u = plan(seed);
            int[] b = u.bunkerSpawn(), w = u.warehouseCentre();
            assertTrue(Math.hypot(b[0] - w[0], b[2] - w[2]) >= 100, "seed " + seed);
            assertFalse(u.chests().isEmpty());
            for (int[] c : u.chests()) assertEquals(Cell.CHEST, u.cells().get(Underground.key(c[0], c[1], c[2])));
        }
    }

    @Test
    void everythingIsReachableOnFoot() {
        for (long seed : SEEDS) {
            Underground u = plan(seed);
            Set<Long> seen = walk(u, u.bunkerSpawn());
            int[] w = u.warehouseCentre();
            assertTrue(seen.contains(Underground.key(w[0], w[1], w[2])), "warehouse floor, seed " + seed);
            assertTrue(u.exits().size() >= 10, "hatch, manholes and the stairs");
            for (int[] e : u.exits()) {
                boolean in = seen.contains(Underground.key(e[0], e[1], e[2])) || seen.contains(Underground.key(e[0], e[1] + 1, e[2]));
                assertTrue(in, "exit " + e[0] + "," + e[1] + "," + e[2] + " seed " + seed);
            }
        }
    }

    @Test
    void nothingCutsTheStreetLevelOutsideShafts() {
        for (long seed : SEEDS) {
            Underground u = plan(seed);
            CityLayout layout = CityLayout.generate(seed, 3, 4);
            int hatches = 0;
            for (Map.Entry<Long, Cell> e : u.cells().entrySet()) {
                int[] p = Underground.unpack(e.getKey());
                assertTrue(p[1] < CityLayout.FLOOR_Y, "nothing above the street surface");
                if (p[1] != CityLayout.FLOOR_Y - 1) continue;
                Cell c = e.getValue();
                if (c == Cell.HATCH) {
                    hatches++;
                    assertTrue(u.bunkerLot().contains(p[0], p[2]), "hatch inside the bunker house");
                } else if (c == Cell.MANHOLE || c == Cell.AIR || c == Cell.STAIR) {
                    assertTrue(layout.isRoad(p[0], p[2]), c + " opening on a road at " + p[0] + "," + p[2]);
                } else {
                    fail(c + " at street level " + p[0] + "," + p[2]);
                }
            }
            assertEquals(1, hatches);
        }
    }

    @Test
    void everyLadderHangsOnSolidRock() {
        for (long seed : SEEDS) {
            Underground u = plan(seed);
            for (Map.Entry<Long, Cell> e : u.cells().entrySet()) {
                if (e.getValue() != Cell.LADDER) continue;
                int[] p = Underground.unpack(e.getKey());
                Facing f = u.ladderFacing(e.getKey());
                Cell behind = at(u, p[0] - f.dx(), p[1], p[2] - f.dz());
                assertTrue(behind == null || behind == Cell.WALL || behind == Cell.FLOOR,
                        "ladder at " + p[0] + "," + p[1] + "," + p[2] + " backs onto " + behind);
            }
        }
    }

    @Test
    void deterministic() {
        Underground a = plan(99), b = plan(99);
        assertEquals(a.cells(), b.cells());
        assertArrayEquals(a.bunkerSpawn(), b.bunkerSpawn());
        assertArrayEquals(a.warehouseCentre(), b.warehouseCentre());
    }

    @Test
    void planIsQuick() {
        plan(5); // warm-up
        long t = System.nanoTime();
        plan(6);
        assertTrue(System.nanoTime() - t < 200_000_000L);
    }

    // --- walking model: feet cell + head cell clear, something to stand on, jump one block, climb ladders ---

    private static Cell at(Underground u, int x, int y, int z) {
        return u.cells().get(Underground.key(x, y, z));
    }

    private static boolean clear(Underground u, int x, int y, int z) {
        Cell c = at(u, x, y, z);
        if (c == null) return y >= CityLayout.FLOOR_Y; // street air above, rock and road below
        return c == Cell.AIR || c == Cell.LADDER || c == Cell.HATCH || c == Cell.MANHOLE || c == Cell.WATER;
    }

    private static boolean held(Underground u, int x, int y, int z) {
        Cell feet = at(u, x, y, z);
        if (feet == Cell.LADDER || feet == Cell.WATER) return true;
        return !clear(u, x, y - 1, z) || at(u, x, y - 1, z) == Cell.LADDER;
    }

    private static boolean fits(Underground u, int x, int y, int z) {
        return clear(u, x, y, z) && clear(u, x, y + 1, z);
    }

    private static Set<Long> walk(Underground u, int[] start) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(Underground.key(start[0], start[1], start[2]));
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!todo.isEmpty()) {
            int[] p = todo.poll();
            int x = p[0], y = p[1], z = p[2];
            if (y >= CityLayout.FLOOR_Y) continue; // out on the street
            java.util.List<int[]> next = new java.util.ArrayList<>();
            for (int[] d : dirs) {
                int nx = x + d[0], nz = z + d[1];
                if (fits(u, nx, y, nz)) {
                    int ny = y;
                    while (!held(u, nx, ny, nz) && fits(u, nx, ny - 1, nz)) ny--;
                    if (held(u, nx, ny, nz)) next.add(new int[]{nx, ny, nz});
                } else if (!clear(u, nx, y, nz) && fits(u, nx, y + 1, nz) && clear(u, x, y + 2, z)) {
                    next.add(new int[]{nx, y + 1, nz}); // step or jump up one block
                }
            }
            if (at(u, x, y, z) == Cell.LADDER && clear(u, x, y + 2, z)) next.add(new int[]{x, y + 1, z});
            if (fits(u, x, y - 1, z)) next.add(new int[]{x, y - 1, z});
            for (int[] n : next) {
                if (seen.add(Underground.key(n[0], n[1], n[2]))) todo.add(n);
            }
        }
        return seen;
    }
}
