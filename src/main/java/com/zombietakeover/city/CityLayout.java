package com.zombietakeover.city;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The city plan: an 8x8 grid of lots separated by roads, ringed by a wall with four gates.
 * Pure function of (seed, markets, depots) so world generation and match logic agree.
 */
public final class CityLayout {
    /**
     * First air layer above the ground: the street level. Bedrock -64, stone -63..-40 (room for sewers and a
     * bunker), dirt -39..-38, grass -37.
     */
    public static final int FLOOR_Y = -36;
    public static final int GRID = 8;
    public static final int LOT = 20;
    public static final int ROAD = 6;
    public static final int STRIDE = LOT + ROAD;
    /** Interior spans [-HALF, HALF) on both axes. */
    public static final int HALF = (GRID * LOT + (GRID + 1) * ROAD) / 2;
    /** Min Chebyshev distance between supply-site centres (adjacent lots are STRIDE apart). */
    static final int MIN_SITE_SPACING = 40;

    private final List<Lot> lots;

    private CityLayout(List<Lot> lots) {
        this.lots = List.copyOf(lots);
    }

    public static CityLayout generate(long seed, int markets, int depots) {
        Random rng = new Random(seed);
        LotType[] types = new LotType[GRID * GRID];
        int mid = GRID / 2;
        List<Integer> free = new ArrayList<>();
        for (int j = 0; j < GRID; j++) {
            for (int i = 0; i < GRID; i++) {
                int idx = j * GRID + i;
                boolean plaza = (i == mid - 1 || i == mid) && (j == mid - 1 || j == mid);
                if (plaza) types[idx] = LotType.PLAZA; else free.add(idx);
            }
        }
        Collections.shuffle(free, rng);

        List<Integer> sites = pickSpread(free, markets + depots);
        for (int k = 0; k < sites.size(); k++) {
            types[sites.get(k)] = k < markets ? LotType.MARKET : LotType.DEPOT;
        }
        free.removeAll(sites);

        int posts = Math.max(4, free.size() / 8);
        for (int k = 0; k < free.size(); k++) {
            types[free.get(k)] = k < posts ? LotType.GUARD_POST : LotType.HOUSE;
        }

        List<Lot> out = new ArrayList<>(GRID * GRID);
        for (int idx = 0; idx < types.length; idx++) {
            int i = idx % GRID, j = idx / GRID;
            // Every lot has road on all four sides, so any front works; drawn last so types match older builds.
            Facing f = types[idx] == LotType.PLAZA ? Facing.NORTH : Facing.values()[rng.nextInt(4)];
            out.add(new Lot(idx, types[idx], lotMin(i), lotMin(j), LOT, f));
        }
        return new CityLayout(out);
    }

    /** Greedy pick from a shuffled list, keeping picks apart; relaxes spacing only if it can't fit them all. */
    private static List<Integer> pickSpread(List<Integer> shuffled, int n) {
        for (int spacing = MIN_SITE_SPACING; spacing >= 0; spacing -= STRIDE) {
            List<Integer> picked = new ArrayList<>();
            for (int idx : shuffled) {
                if (picked.size() == n) break;
                boolean ok = true;
                for (int p : picked) {
                    if (chebyshev(idx, p) < spacing) { ok = false; break; }
                }
                if (ok) picked.add(idx);
            }
            if (picked.size() == n) return picked;
        }
        return new ArrayList<>(shuffled.subList(0, Math.min(n, shuffled.size())));
    }

    private static int chebyshev(int a, int b) {
        return Math.max(Math.abs(a % GRID - b % GRID), Math.abs(a / GRID - b / GRID)) * STRIDE;
    }

    private static int lotMin(int cell) { return -HALF + ROAD + cell * STRIDE; }

    public int half() { return HALF; }

    public List<Lot> lots() { return lots; }

    public Lot lot(int index) { return lots.get(index); }

    public boolean inside(int x, int z) {
        return x >= -HALF && x < HALF && z >= -HALF && z < HALF;
    }

    /** Lot containing the column, or null for roads and anything outside the city. */
    public Lot lotAt(int x, int z) {
        if (!inside(x, z)) return null;
        int ox = x + HALF - ROAD, oz = z + HALF - ROAD;
        if (ox < 0 || oz < 0) return null;
        int i = ox / STRIDE, j = oz / STRIDE;
        if (i >= GRID || j >= GRID || ox % STRIDE >= LOT || oz % STRIDE >= LOT) return null;
        return lots.get(j * GRID + i);
    }

    public boolean isRoad(int x, int z) {
        return inside(x, z) && lotAt(x, z) == null;
    }

    /** One-block wall ring just outside the interior; gaps at the gates. */
    public boolean isWall(int x, int z) {
        return onWallRing(x, z) && !isGate(x, z);
    }

    public boolean isGate(int x, int z) {
        if (!onWallRing(x, z)) return false;
        int along = (x == -HALF - 1 || x == HALF) ? z : x;
        int roadStart = -HALF + (GRID / 2) * STRIDE;
        return along >= roadStart && along < roadStart + ROAD;
    }

    private boolean onWallRing(int x, int z) {
        boolean inX = x >= -HALF - 1 && x <= HALF;
        boolean inZ = z >= -HALF - 1 && z <= HALF;
        return inX && inZ && (x == -HALF - 1 || x == HALF || z == -HALF - 1 || z == HALF);
    }

    /** Centre column of each gate gap: north, south, west, east. */
    public List<int[]> gates() {
        int c = -HALF + (GRID / 2) * STRIDE + ROAD / 2;
        return List.of(new int[]{c, -HALF - 1}, new int[]{c, HALF}, new int[]{-HALF - 1, c}, new int[]{HALF, c});
    }

    /** The road spot from {@link #spawnSpots()} closest to the column (used to bring escapees back inside). */
    public int[] nearestSpot(int x, int z) {
        int[] best = null;
        double bestD = Double.MAX_VALUE;
        for (int[] p : spawnSpots()) {
            double d = Math.hypot(p[0] - x, p[1] - z);
            if (d < bestD) { bestD = d; best = p; }
        }
        return best;
    }

    /**
     * Where a player may appear: points along the middle of every road, every 4 blocks, away from the gates
     * (12 blocks) and the plaza turret (20 blocks).
     */
    public List<int[]> spawnSpots() {
        java.util.LinkedHashMap<Long, int[]> out = new java.util.LinkedHashMap<>();
        for (int k = 0; k <= GRID; k++) {
            int c = -HALF + k * STRIDE + ROAD / 2;
            for (int t = -HALF + ROAD / 2; t < HALF; t += 4) {
                for (int[] p : new int[][]{{c, t}, {t, c}}) {
                    if (!isRoad(p[0], p[1]) || Math.hypot(p[0], p[1]) < 20) continue;
                    boolean nearGate = false;
                    for (int[] g : gates()) nearGate |= Math.hypot(p[0] - g[0], p[1] - g[1]) < 12;
                    if (!nearGate) out.put(((long) p[0] << 32) ^ (p[1] & 0xffffffffL), p);
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    /** Crate cells {lx, lz} in lot-local coordinates for a market or depot. Empty for other lots. */
    public static List<int[]> cratesLocal(Lot lot) {
        if (!lot.isSupplySite()) return List.of();
        return lot.type() == LotType.MARKET
                ? List.of(new int[]{5, 5}, new int[]{14, 5}, new int[]{5, 14}, new int[]{14, 14}, new int[]{9, 9})
                : List.of(new int[]{4, 4}, new int[]{15, 4}, new int[]{4, 15}, new int[]{15, 15}, new int[]{9, 9}, new int[]{10, 10});
    }

    /** Crate columns (x,z) for a market or depot; the crate sits on the lot floor. Empty for other lots. */
    public List<int[]> crates(Lot lot) {
        List<int[]> out = new ArrayList<>();
        for (int[] o : cratesLocal(lot)) out.add(lot.toWorld(o[0], o[1]));
        return out;
    }
}
