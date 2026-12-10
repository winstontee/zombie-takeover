package com.zombietakeover.city;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CityLayoutTest {

    private static long count(CityLayout l, LotType t) {
        return l.lots().stream().filter(x -> x.type() == t).count();
    }

    private static CityLayout city(long seed) { return CityLayout.generate(seed, 3, 4); }

    @Test
    void sameSeedGivesIdenticalLayout() {
        CityLayout a = city(42L), b = city(42L);
        assertEquals(a.lots(), b.lots());
        for (int x = -a.half(); x < a.half(); x += 3)
            for (int z = -a.half(); z < a.half(); z += 3) assertEquals(a.tileAt(x, z), b.tileAt(x, z));
    }

    @Test
    void differentSeedsGiveDifferentLayouts() {
        assertNotEquals(city(1L).lots(), city(2L).lots());
    }

    @Test
    void defaultCountsOfMarketsDepotsPlazaPostsAndHouses() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            assertEquals(3, count(l, LotType.MARKET), "seed " + seed);
            assertEquals(4, count(l, LotType.DEPOT), "seed " + seed);
            assertEquals(4, count(l, LotType.PLAZA), "seed " + seed);
            assertTrue(count(l, LotType.GUARD_POST) >= 4, "seed " + seed + ": at least 4 guard posts");
            assertTrue(count(l, LotType.HOUSE) >= 30, "seed " + seed + ": houses " + count(l, LotType.HOUSE));
        }
    }

    @Test
    void generatesWithTheMostSupplySitesTheConfigAllows() {
        // markets and depots go up to 10 each: they can't all sit 40 apart, so spacing gives way instead of failing.
        for (long seed = 0; seed < 5; seed++) {
            CityLayout l = CityLayout.generate(seed, 10, 10);
            assertEquals(10, count(l, LotType.MARKET), "seed " + seed);
            assertEquals(10, count(l, LotType.DEPOT), "seed " + seed);
            assertTrue(count(l, LotType.GUARD_POST) >= 4, "seed " + seed);
            assertTrue(count(l, LotType.HOUSE) >= 4, "seed " + seed + ": somewhere for people to live");
        }
    }

    @Test
    void generatesWithTheFewestSupplySites() {
        CityLayout l = CityLayout.generate(4L, 1, 1);
        assertEquals(1, count(l, LotType.MARKET));
        assertEquals(1, count(l, LotType.DEPOT));
    }

    @Test
    void plazaSurroundsTheTurretAtOrigin() {
        CityLayout l = city(7L);
        assertTrue(l.isRoad(0, 0), "the turret stands on the crossing between the plaza lots");
        assertEquals(LotType.PLAZA, l.lotAt(5, 5).type());
        assertEquals(LotType.PLAZA, l.lotAt(-6, -6).type());
        assertEquals(LotType.PLAZA, l.lotAt(5, -6).type());
        assertEquals(LotType.PLAZA, l.lotAt(-6, 5).type());
    }

    @Test
    void supplySitesAreSpreadOut() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            List<Lot> sites = l.lots().stream().filter(Lot::isSupplySite).toList();
            for (int i = 0; i < sites.size(); i++) {
                for (int j = i + 1; j < sites.size(); j++) {
                    Lot a = sites.get(i), b = sites.get(j);
                    int d = Math.max(Math.abs(a.centerX() - b.centerX()), Math.abs(a.centerZ() - b.centerZ()));
                    assertTrue(d >= 40, "seed " + seed + ": sites " + a.index() + " and " + b.index() + " are " + d + " apart");
                }
            }
        }
    }

    @Test
    void fourGatesSitInTheWallOpeningOntoStreets() {
        CityLayout l = city(3L);
        assertEquals(4, l.gates().size());
        for (int[] g : l.gates()) {
            assertTrue(l.isGate(g[0], g[1]), "gate gap at " + g[0] + "," + g[1]);
            assertFalse(l.isWall(g[0], g[1]));
            // Step one block inside: a street.
            int ix = g[0] + (g[0] <= -l.half() ? 1 : g[0] >= l.half() ? -1 : 0);
            int iz = g[1] + (g[1] <= -l.half() ? 1 : g[1] >= l.half() ? -1 : 0);
            assertTrue(l.isRoad(ix, iz), "the gate at " + g[0] + "," + g[1] + " opens onto a street");
        }
        assertTrue(l.isWall(-l.half() - 1, -50));
        assertTrue(l.isWall(50, l.half()));
    }

    @Test
    void supplySitesHaveAtLeastFourCratesInsideTheLot() {
        CityLayout l = city(11L);
        for (Lot lot : l.lots()) {
            List<int[]> crates = l.crates(lot);
            if (!lot.isSupplySite()) {
                assertTrue(crates.isEmpty());
                continue;
            }
            assertTrue(crates.size() >= 4);
            for (int[] c : crates) assertTrue(lot.contains(c[0], c[1]));
        }
    }

    @Test
    void everyInteriorColumnHasOneTileAndLotsMatchTheirTiles() {
        CityLayout l = city(5L);
        for (int x = -l.half(); x < l.half(); x++) {
            for (int z = -l.half(); z < l.half(); z++) {
                Tile t = l.tileAt(x, z);
                assertNotNull(t, x + "," + z);
                assertEquals(t == Tile.LOT, l.lotAt(x, z) != null, "column " + x + "," + z + " is " + t);
                assertFalse(l.isWall(x, z));
            }
        }
        assertNull(l.tileAt(l.half() + 5, 0));
        assertNull(l.lotAt(l.half() + 5, 0));
        assertFalse(l.isRoad(l.half() + 5, 0));
    }

    @Test
    void lotsNeverOverlapAndLotAtFindsThem() {
        for (long seed = 0; seed < 10; seed++) {
            CityLayout l = city(seed);
            Set<Long> taken = new HashSet<>();
            for (Lot lot : l.lots()) {
                assertSame(lot, l.lot(lot.index()));
                for (int x = lot.minX(); x <= lot.maxX(); x++) {
                    for (int z = lot.minZ(); z <= lot.maxZ(); z++) {
                        assertTrue(l.inside(x, z), "seed " + seed + ": lot " + lot.index() + " pokes outside the wall");
                        assertTrue(taken.add(((long) x << 32) ^ (z & 0xffffffffL)), "seed " + seed + ": lots overlap at " + x + "," + z);
                        assertSame(lot, l.lotAt(x, z));
                    }
                }
            }
        }
    }

    @Test
    void everyDoorOpensOntoAWalkway() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            for (Lot lot : l.lots()) {
                if (lot.type() == LotType.PLAZA) continue;
                for (int lx = 9; lx <= 10; lx++) {
                    int[] out = lot.toWorld(lx, -1);
                    assertTrue(l.isWalkway(out[0], out[1]), "seed " + seed + ": " + lot + " door opens onto " + l.tileAt(out[0], out[1]));
                }
            }
        }
    }

    @Test
    void everyWalkwayIsReachableFromThePlaza() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            Set<Long> seen = new HashSet<>();
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(new int[]{0, 0});
            seen.add(0L);
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = c[0] + d[0], z = c[1] + d[1];
                    if (!l.isWalkway(x, z) || !seen.add(((long) x << 32) ^ (z & 0xffffffffL))) continue;
                    q.add(new int[]{x, z});
                }
            }
            for (int x = -l.half(); x < l.half(); x++)
                for (int z = -l.half(); z < l.half(); z++)
                    if (l.isWalkway(x, z)) assertTrue(seen.contains(((long) x << 32) ^ (z & 0xffffffffL)),
                            "seed " + seed + ": " + l.tileAt(x, z) + " at " + x + "," + z + " can't be reached from the plaza");
        }
    }

    @Test
    void streetsWindAndHaveDeadEnds() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            assertTrue(l.deadEnds().size() >= 3, "seed " + seed + ": dead ends " + l.deadEnds().size());
            for (int[] d : l.deadEnds()) assertTrue(l.isRoad(d[0], d[1]), "seed " + seed + ": dead end off the street");
            assertTrue(l.turns() >= 10, "seed " + seed + ": turns " + l.turns());
        }
    }

    @Test
    void alleysAndYardsExist() {
        for (long seed = 0; seed < 20; seed++) {
            CityLayout l = city(seed);
            int alleys = 0, yards = 0;
            for (int x = -l.half(); x < l.half(); x++) {
                for (int z = -l.half(); z < l.half(); z++) {
                    if (l.tileAt(x, z) == Tile.ALLEY) alleys++;
                    if (l.tileAt(x, z) == Tile.YARD) yards++;
                }
            }
            assertTrue(alleys >= 100, "seed " + seed + ": alley cells " + alleys);
            assertTrue(yards > 0, "seed " + seed + ": no yards");
        }
    }

    @Test
    void lotsFaceEveryDirection() {
        Set<Facing> seen = EnumSet.noneOf(Facing.class);
        for (long seed = 0; seed < 20; seed++) for (Lot lot : city(seed).lots()) seen.add(lot.facing());
        assertEquals(EnumSet.allOf(Facing.class), seen);
    }

    @Test
    void generatesQuickly() {
        long t0 = System.nanoTime();
        for (long seed = 100; seed < 120; seed++) city(seed);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(ms < 2000, "20 cities took " + ms + " ms");
    }

    @Test
    void spawnSpotsAreRoadsAwayFromGatesAndPlaza() {
        CityLayout l = city(9L);
        List<int[]> spots = l.spawnSpots();
        assertTrue(spots.size() > 50, "plenty of places to appear: " + spots.size());
        for (int[] s : spots) {
            assertTrue(l.isRoad(s[0], s[1]), "spawn on a road");
            assertFalse(l.isWall(s[0], s[1]) || l.isGate(s[0], s[1]));
            assertTrue(Math.hypot(s[0], s[1]) >= 20, "too close to the plaza turret");
            for (int[] g : l.gates()) assertTrue(Math.hypot(s[0] - g[0], s[1] - g[1]) >= 12, "too close to a gate");
        }
    }
}
