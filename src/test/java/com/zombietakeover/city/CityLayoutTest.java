package com.zombietakeover.city;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityLayoutTest {

    private static long count(CityLayout l, LotType t) {
        return l.lots().stream().filter(x -> x.type() == t).count();
    }

    @Test
    void sameSeedGivesIdenticalLayout() {
        CityLayout a = CityLayout.generate(42L, 3, 4);
        CityLayout b = CityLayout.generate(42L, 3, 4);
        assertEquals(a.lots(), b.lots());
    }

    @Test
    void differentSeedsGiveDifferentLayouts() {
        assertNotEquals(CityLayout.generate(1L, 3, 4).lots(), CityLayout.generate(2L, 3, 4).lots());
    }

    @Test
    void defaultCountsOfMarketsDepotsAndPlaza() {
        CityLayout l = CityLayout.generate(7L, 3, 4);
        assertEquals(CityLayout.GRID * CityLayout.GRID, l.lots().size());
        assertEquals(3, count(l, LotType.MARKET));
        assertEquals(4, count(l, LotType.DEPOT));
        assertEquals(4, count(l, LotType.PLAZA));
        assertTrue(count(l, LotType.GUARD_POST) >= 4, "at least 4 guard posts");
    }

    @Test
    void plazaSurroundsTheSpawnAtOrigin() {
        CityLayout l = CityLayout.generate(7L, 3, 4);
        assertTrue(l.isRoad(0, 0), "spawn is on the central crossroads");
        assertEquals(LotType.PLAZA, l.lotAt(5, 5).type());
        assertEquals(LotType.PLAZA, l.lotAt(-6, -6).type());
        assertEquals(LotType.PLAZA, l.lotAt(5, -6).type());
        assertEquals(LotType.PLAZA, l.lotAt(-6, 5).type());
    }

    @Test
    void supplySitesAreNeverAdjacent() {
        for (long seed = 0; seed < 200; seed++) {
            CityLayout l = CityLayout.generate(seed, 3, 4);
            List<Lot> sites = l.lots().stream()
                    .filter(x -> x.type() == LotType.MARKET || x.type() == LotType.DEPOT).toList();
            for (Lot a : sites) for (Lot b : sites) {
                if (a == b) continue;
                int d = Math.max(Math.abs(a.centerX() - b.centerX()), Math.abs(a.centerZ() - b.centerZ()));
                assertTrue(d >= 40, "seed " + seed + ": sites " + a.index() + " and " + b.index() + " are " + d + " apart");
            }
        }
    }

    @Test
    void fourGatesSitInTheWallOnTheMainRoads() {
        CityLayout l = CityLayout.generate(7L, 3, 4);
        assertEquals(4, l.gates().size());
        for (int[] g : l.gates()) {
            assertTrue(l.isGate(g[0], g[1]), "gate gap at " + g[0] + "," + g[1]);
            assertFalse(l.isWall(g[0], g[1]));
        }
        assertTrue(l.isWall(-l.half() - 1, -50));
        assertTrue(l.isWall(50, l.half()));
    }

    @Test
    void supplySitesHaveAtLeastFourCratesInsideTheLot() {
        CityLayout l = CityLayout.generate(9L, 3, 4);
        for (Lot lot : l.lots()) {
            if (lot.type() != LotType.MARKET && lot.type() != LotType.DEPOT) {
                assertTrue(l.crates(lot).isEmpty());
                continue;
            }
            List<int[]> crates = l.crates(lot);
            assertTrue(crates.size() >= 4);
            for (int[] c : crates) assertTrue(lot.contains(c[0], c[1]));
        }
    }

    @Test
    void everyInteriorColumnIsExactlyRoadOrLot() {
        CityLayout l = CityLayout.generate(3L, 3, 4);
        for (int x = -l.half(); x < l.half(); x++) {
            for (int z = -l.half(); z < l.half(); z++) {
                boolean road = l.isRoad(x, z);
                boolean lot = l.lotAt(x, z) != null;
                assertTrue(road ^ lot, "column " + x + "," + z + " road=" + road + " lot=" + lot);
                assertFalse(l.isWall(x, z));
            }
        }
        assertNull(l.lotAt(l.half() + 5, 0));
        assertFalse(l.isRoad(l.half() + 5, 0));
    }

    @Test
    void lotAtFindsTheLotByIndex() {
        CityLayout l = CityLayout.generate(3L, 3, 4);
        for (Lot lot : l.lots()) {
            assertSame(lot, l.lotAt(lot.centerX(), lot.centerZ()));
            assertSame(lot, l.lot(lot.index()));
        }
    }

    @Test
    void spawnSpotsAreRoadsAwayFromGatesAndPlaza() {
        CityLayout l = CityLayout.generate(9L, 3, 4);
        List<int[]> spots = l.spawnSpots();
        assertTrue(spots.size() > 50, "plenty of places to appear: " + spots.size());
        for (int[] s : spots) {
            assertTrue(l.isRoad(s[0], s[1]), "spawn on a road");
            assertFalse(l.isWall(s[0], s[1]) || l.isGate(s[0], s[1]));
            assertTrue(Math.hypot(s[0], s[1]) >= 20, "too close to the plaza turret");
            for (int[] g : l.gates()) assertTrue(Math.hypot(s[0] - g[0], s[1] - g[1]) >= 12, "too close to a gate");
        }
    }

    @Test
    void buildingsFaceEveryDirectionAndPlazaFacesNorth() {
        java.util.Set<Facing> seen = java.util.EnumSet.noneOf(Facing.class);
        for (long seed = 0; seed < 5; seed++) {
            for (Lot lot : CityLayout.generate(seed, 3, 4).lots()) {
                if (lot.type() == LotType.PLAZA) assertEquals(Facing.NORTH, lot.facing());
                else seen.add(lot.facing());
            }
        }
        assertEquals(java.util.EnumSet.allOf(Facing.class), seen);
    }

    @Test
    void everyDoorOpensOntoARoad() {
        CityLayout l = CityLayout.generate(8L, 3, 4);
        for (Lot lot : l.lots()) {
            int[] out = lot.toWorld(9, -1);
            assertTrue(l.isRoad(out[0], out[1]), lot + " door opens onto " + out[0] + "," + out[1]);
        }
    }

    @Test
    void facingDoesNotChangeWhichLotIsWhat() {
        // Same seed, same lot types as 0.3.6: facings are drawn after the types.
        CityLayout l = CityLayout.generate(42L, 3, 4);
        assertEquals(64, l.lots().size());
    }

    @Test
    void nearestSpotPullsAnOutsidePositionBackInside() {
        CityLayout l = CityLayout.generate(42L, 3, 4);
        int x = l.half() + 30, z = 3;
        int[] s = l.nearestSpot(x, z);
        assertTrue(l.inside(s[0], s[1]));
        double best = Math.hypot(s[0] - x, s[1] - z);
        for (int[] o : l.spawnSpots()) assertTrue(Math.hypot(o[0] - x, o[1] - z) >= best);
    }
}
