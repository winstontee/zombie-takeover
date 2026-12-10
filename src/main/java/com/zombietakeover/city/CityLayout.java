package com.zombietakeover.city;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The city plan: a tile map of every block column inside the wall. A fixed plaza sits at the centre with a ring
 * road around it; four jogging boulevards run in from the wall gates; side streets grow from them by walkers that
 * turn, branch and stop in dead ends; sidewalks line every street; 20x20 lots face the sidewalks; what is left
 * becomes alleys and yards. Pure function of (seed, markets, depots) so world generation and match logic agree.
 */
public final class CityLayout {
    /**
     * First air layer above the ground: the street level. Bedrock -64, stone -63..-40 (room for sewers and a
     * bunker), dirt -39..-38, grass -37.
     */
    public static final int FLOOR_Y = -36;
    /** Interior spans [-HALF, HALF) on both axes. */
    public static final int HALF = 107;
    static final int SIZE = 2 * HALF;
    /** Width of every street, and of the gate gaps. */
    public static final int ROAD = 6;
    static final int LOT = 20;
    /** The gate gaps and the plaza cross span [GATE_MIN, GATE_MIN + ROAD), centred on the turret. */
    static final int GATE_MIN = -ROAD / 2;
    /** The plaza block spans [-PLAZA, PLAZA). */
    static final int PLAZA = 23;
    /** Min Chebyshev distance between supply-site centres (relaxed only when the sites can't all fit). */
    static final int MIN_SITE_SPACING = 40;
    static final int STRICT_ATTEMPTS = 50;

    private static final Tile[] TILES = Tile.values();

    private final List<Lot> lots;
    /** Tile ordinal per column. */
    private final byte[] tiles;
    /** Lot index + 1 per column, 0 for none. */
    private final short[] lotIds;
    private final List<int[]> deadEnds;
    private final int turns;

    private CityLayout(List<Lot> lots, byte[] tiles, short[] lotIds, List<int[]> deadEnds, int turns) {
        this.lots = List.copyOf(lots);
        this.tiles = tiles;
        this.lotIds = lotIds;
        this.deadEnds = List.copyOf(deadEnds);
        this.turns = turns;
    }

    public static CityLayout generate(long seed, int markets, int depots) {
        // Strict first; then, for settings asking for more supply sites than fit 40 apart, let spacing and the
        // house count give way rather than fail to make a city at all.
        for (int attempt = 0; attempt < 100; attempt++) {
            CityLayout l = new Gen(seed + attempt, markets, depots, attempt >= STRICT_ATTEMPTS).build();
            if (l != null) return l;
        }
        throw new IllegalStateException("no city fits " + markets + " markets and " + depots + " depots");
    }

    public int half() { return HALF; }

    public List<Lot> lots() { return lots; }

    public Lot lot(int index) { return lots.get(index); }

    public boolean inside(int x, int z) {
        return x >= -HALF && x < HALF && z >= -HALF && z < HALF;
    }

    private static int idx(int x, int z) { return (x + HALF) + (z + HALF) * SIZE; }

    /** What covers the column, or null outside the wall. */
    public Tile tileAt(int x, int z) {
        return inside(x, z) ? TILES[tiles[idx(x, z)]] : null;
    }

    /** Lot containing the column, or null for streets, alleys, yards and anything outside the city. */
    public Lot lotAt(int x, int z) {
        if (!inside(x, z)) return null;
        int id = lotIds[idx(x, z)];
        return id == 0 ? null : lots.get(id - 1);
    }

    /** The carriageway itself: where cars would drive and players spawn. */
    public boolean isRoad(int x, int z) { return tileAt(x, z) == Tile.ROAD; }

    /** Open ground anyone can walk along: road, sidewalk or alley. */
    public boolean isWalkway(int x, int z) {
        Tile t = tileAt(x, z);
        return t == Tile.ROAD || t == Tile.SIDEWALK || t == Tile.ALLEY;
    }

    /** Road columns {x, z} at the closed end of each dead-end street. */
    public List<int[]> deadEnds() { return deadEnds; }

    /** How many times the streets turn a corner (a sideways jog counts twice). */
    public int turns() { return turns; }

    /** One-block wall ring just outside the interior; gaps at the gates. */
    public boolean isWall(int x, int z) {
        return onWallRing(x, z) && !isGate(x, z);
    }

    public boolean isGate(int x, int z) {
        if (!onWallRing(x, z)) return false;
        int along = (x == -HALF - 1 || x == HALF) ? z : x;
        return along >= GATE_MIN && along < GATE_MIN + ROAD;
    }

    private boolean onWallRing(int x, int z) {
        boolean inX = x >= -HALF - 1 && x <= HALF;
        boolean inZ = z >= -HALF - 1 && z <= HALF;
        return inX && inZ && (x == -HALF - 1 || x == HALF || z == -HALF - 1 || z == HALF);
    }

    /** Centre column of each gate gap: north, south, west, east. */
    public List<int[]> gates() {
        int c = GATE_MIN + ROAD / 2;
        return List.of(new int[]{c, -HALF - 1}, new int[]{c, HALF}, new int[]{-HALF - 1, c}, new int[]{HALF, c});
    }

    /**
     * Where a player may appear: road columns on a 4-block lattice with road all round them, away from the gates
     * (12 blocks) and the plaza turret (20 blocks).
     */
    public List<int[]> spawnSpots() {
        List<int[]> out = new ArrayList<>();
        for (int z = -HALF + 1; z < HALF - 1; z++) {
            for (int x = -HALF + 1; x < HALF - 1; x++) {
                if (Math.floorMod(x, 4) != 0 || Math.floorMod(z, 4) != 0 || Math.hypot(x, z) < 20) continue;
                boolean open = true;
                for (int dz = -1; dz <= 1 && open; dz++)
                    for (int dx = -1; dx <= 1 && open; dx++) open = isRoad(x + dx, z + dz);
                if (!open) continue;
                boolean nearGate = false;
                for (int[] g : gates()) nearGate |= Math.hypot(x - g[0], z - g[1]) < 12;
                if (!nearGate) out.add(new int[]{x, z});
            }
        }
        return out;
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

    /** One attempt at a city from one seed; {@link #build} returns null if it misses the counts. */
    private static final class Gen {
        static final byte EMPTY = -1;
        static final byte R = (byte) Tile.ROAD.ordinal(), S = (byte) Tile.SIDEWALK.ordinal(),
                A = (byte) Tile.ALLEY.ordinal(), Y = (byte) Tile.YARD.ordinal(), L = (byte) Tile.LOT.ordinal();
        /**
         * Lateral room a street needs from a parallel one: main streets leave room for two rows of lots back to back
         * (2 + 20 + 20 + 2); second-pass lanes for one row and a little yard.
         */
        static final int MAIN_GAP = 44, LANE_GAP = 30;
        /** Side streets branch off a stretch every 24..48 blocks. */
        static final int BRANCH_MIN = 24, BRANCH_SPAN = 25;
        /** A side street shorter than this is undone. */
        static final int MIN_WALK = 12;
        /** Lanes are added until the city has this many dead ends (or eight lanes). */
        static final int DEAD_ENDS = 4;
        static final int PACK_TRIES = 4;

        final Random rng;
        final int markets, depots;
        final boolean relaxed;
        final byte[] t = new byte[SIZE * SIZE];
        final short[] lotOf = new short[SIZE * SIZE];
        /** Placed lots: {minX, minZ, facing ordinal}. */
        final List<int[]> placed = new ArrayList<>();
        final List<int[]> deadEnds = new ArrayList<>();
        /** Branch starts: {facing ordinal, along, lateral min}. */
        final ArrayDeque<int[]> branches = new ArrayDeque<>();
        int turns;
        int gap = MAIN_GAP;
        /** Every straight stretch of street: {alongX 1/0, a0, a1, lateral min}. */
        final List<int[]> stretches = new ArrayList<>();

        Gen(long seed, int markets, int depots, boolean relaxed) {
            this.relaxed = relaxed;
            this.rng = new Random(seed);
            this.markets = markets;
            this.depots = depots;
            java.util.Arrays.fill(t, EMPTY);
        }

        static boolean in(int v) { return v >= -HALF && v < HALF; }

        byte get(int x, int z) { return in(x) && in(z) ? t[idx(x, z)] : EMPTY; }

        void fill(int x0, int z0, int x1, int z1, byte v) {
            for (int z = Math.max(-HALF, Math.min(z0, z1)); z <= Math.min(HALF - 1, Math.max(z0, z1)); z++)
                for (int x = Math.max(-HALF, Math.min(x0, x1)); x <= Math.min(HALF - 1, Math.max(x0, x1)); x++)
                    t[idx(x, z)] = v;
        }

        CityLayout build() {
            plaza();
            for (int k = 0; k < 4; k++) boulevard(k);
            grow();
            // Second pass: lanes and cul-de-sacs pushed into the land the main streets left too deep for lots.
            gap = LANE_GAP;
            for (int[] g : List.copyOf(stretches)) branchesOff(g);
            List<int[]> lanes = new ArrayList<>(branches);
            branches.clear();
            Collections.shuffle(lanes, rng);
            int kept = 0;
            for (int[] b : lanes) {
                if (kept >= 8 || deadEnds.size() >= DEAD_ENDS) break;
                if (walk(Facing.values()[b[0]], b[1], b[2], false)) kept++;
            }
            sidewalks();
            packLots();
            LotType[] types = assignTypes();
            if (types == null) return null;
            leftovers();
            if (!connected()) return null;
            if (!relaxed && (deadEnds.size() < 3 || turns < 10)) return null;

            List<Lot> lots = new ArrayList<>(placed.size());
            for (int i = 0; i < placed.size(); i++) {
                int[] p = placed.get(i);
                lots.add(new Lot(i, types[i], p[0], p[1], LOT, Facing.values()[p[2]]));
            }
            return new CityLayout(lots, t, lotOf, deadEnds, turns);
        }

        /**
         * Four plaza lots round a 6-wide cross at the turret, and a road along the inside of the wall, with side
         * streets branching inward off it.
         */
        void plaza() {
            fill(GATE_MIN, -PLAZA, GATE_MIN + ROAD - 1, PLAZA - 1, R);
            fill(-PLAZA, GATE_MIN, PLAZA - 1, GATE_MIN + ROAD - 1, R);
            int[] mins = {-PLAZA, GATE_MIN + ROAD};
            for (int mz : mins) for (int mx : mins) place(mx, mz, Facing.NORTH);
            int in = HALF - ROAD;
            fill(-HALF, -HALF, HALF - 1, -in - 1, R);
            fill(-HALF, in, HALF - 1, HALF - 1, R);
            fill(-HALF, -HALF, -in - 1, HALF - 1, R);
            fill(in, -HALF, HALF - 1, HALF - 1, R);
            for (int[] g : new int[][]{{1, -in, in - 1, -HALF}, {1, -in, in - 1, in}, {0, -in, in - 1, -HALF}, {0, -in, in - 1, in}}) {
                stretches.add(g);
                branchesOff(g);
            }
        }

        void grow() {
            while (!branches.isEmpty()) {
                int[] b = branches.poll();
                walk(Facing.values()[b[0]], b[1], b[2], true);
            }
        }

        /** Queue side streets off both sides of a stretch, and remember the stretch. */
        void branchesOff(int[] g) {
            if (g[0] == 1) {
                branchesAlong(true, g[1], g[2], g[3], Facing.NORTH);
                branchesAlong(true, g[1], g[2], g[3], Facing.SOUTH);
            } else {
                branchesAlong(false, g[1], g[2], g[3], Facing.WEST);
                branchesAlong(false, g[1], g[2], g[3], Facing.EAST);
            }
        }

        /** Rotate a column a quarter turn k times about the city centre. */
        static int[] rot(int k, int x, int z) {
            for (int i = 0; i < k; i++) { int nx = -1 - z; z = x; x = nx; }
            return new int[]{x, z};
        }

        /** Fill a rectangle given in the frame of boulevard k (which runs in from the north gate there). */
        int[] fillLocal(int k, int x0, int z0, int x1, int z1) {
            int[] a = rot(k, x0, z0), b = rot(k, x1, z1);
            fill(a[0], a[1], b[0], b[1], R);
            return new int[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
        }

        /** A boulevard from the wall road at gate k to the plaza, jogging aside and back on the way. */
        void boulevard(int k) {
            int c = GATE_MIN, z = -HALF + ROAD, stop = -PLAZA - 1;
            int end1 = z + 16 + rng.nextInt(12);
            int end2 = end1 + 16 + rng.nextInt(12);
            if (rng.nextInt(4) == 0 || end2 > stop - 16) {
                branchesFromRect(fillLocal(k, c, z, c + ROAD - 1, stop));
                return;
            }
            int nc = c + (4 + rng.nextInt(7)) * (rng.nextBoolean() ? 1 : -1);
            branchesFromRect(fillLocal(k, c, z, c + ROAD - 1, end1));
            fillLocal(k, Math.min(c, nc), end1 - ROAD + 1, Math.max(c, nc) + ROAD - 1, end1);
            branchesFromRect(fillLocal(k, nc, end1 - ROAD + 1, nc + ROAD - 1, end2));
            fillLocal(k, Math.min(c, nc), end2 - ROAD + 1, Math.max(c, nc) + ROAD - 1, end2);
            branchesFromRect(fillLocal(k, c, end2 - ROAD + 1, c + ROAD - 1, stop));
            turns += 4;
        }

        void branchesFromRect(int[] r) {
            boolean alongX = r[2] - r[0] > r[3] - r[1];
            int[] g = alongX ? new int[]{1, r[0], r[2], r[1]} : new int[]{0, r[1], r[3], r[0]};
            stretches.add(g);
            branchesOff(g);
        }

        /**
         * Queue side streets off one side of a straight stretch of street. The stretch runs along X (or Z) over
         * [a0, a1]; its lateral min is l; the side streets head out toward {@code side}.
         */
        void branchesAlong(boolean alongX, int a0, int a1, int l, Facing side) {
            int start = side.dx() + side.dz() > 0 ? l + ROAD : l - 1;
            for (int p = a0 + 8 + rng.nextInt(16); p + ROAD - 1 <= a1 - 8; p += BRANCH_MIN + rng.nextInt(BRANCH_SPAN)) {
                branches.add(new int[]{side.ordinal(), start, p});
            }
        }

        // Walker coordinates: "along" is the axis the street heads down, "lateral" the one across it.
        byte at(boolean alongX, int a, int b) { return alongX ? get(a, b) : get(b, a); }

        /**
         * Grow one 6-wide street from a branch start. It runs straight, then turns, stops in a dead end, or runs
         * on; it joins any street just ahead; it stops where a parallel street leaves no room for lots.
         * A walk shorter than {@link #MIN_WALK} is undone.
         */
        boolean walk(Facing d, int a, int l, boolean spread) {
            boolean alongX = d == Facing.EAST || d == Facing.WEST;
            int s = alongX ? d.dx() : d.dz();
            List<Integer> painted = new ArrayList<>();
            List<int[]> segs = new ArrayList<>();
            int len = 0, myTurns = 0, segStart = a, last = a - s;
            int run = 16 + rng.nextInt(33);
            boolean joined = false;
            while (true) {
                if (!in(a + s * 8)) break;
                int hit = -1;
                for (int k = 0; k <= 3 && hit < 0; k++)
                    for (int b = l; b < l + ROAD; b++) if (at(alongX, a + s * k, b) == R) { hit = k; break; }
                if (hit >= 0) {
                    for (int k = 0; k < hit; k++) paintRow(alongX, a + s * k, l, painted);
                    len += hit;
                    last = a + s * (hit - 1);
                    joined = true;
                    break;
                }
                if (sideBlocked(alongX, a, l)) break;
                paintRow(alongX, a, l, painted);
                last = a;
                len++;
                a += s;
                if (--run > 0) continue;
                double r = rng.nextDouble();
                if (r < 0.55) {
                    segs.add(new int[]{alongX ? 1 : 0, Math.min(segStart, last), Math.max(segStart, last), l});
                    boolean left = rng.nextBoolean();
                    Facing nd = alongX ? (left ? Facing.NORTH : Facing.SOUTH) : (left ? Facing.WEST : Facing.EAST);
                    int s2 = nd.dx() + nd.dz();
                    int nl = s > 0 ? last - ROAD + 1 : last;
                    a = s2 > 0 ? l + ROAD : l - 1;
                    l = nl;
                    alongX = !alongX;
                    s = s2;
                    segStart = a;
                    last = a - s;
                    myTurns++;
                    run = 16 + rng.nextInt(33);
                } else if (r < 0.70) {
                    break;
                } else {
                    run = 16 + rng.nextInt(33);
                }
            }
            if (len < MIN_WALK) {
                for (int i : painted) t[i] = EMPTY;
                return false;
            }
            if (last != segStart - s) segs.add(new int[]{alongX ? 1 : 0, Math.min(segStart, last), Math.max(segStart, last), l});
            if (!joined && last != segStart - s) deadEnd(alongX, s, last, l);
            turns += myTurns;
            for (int[] g : segs) {
                stretches.add(g);
                if (spread) branchesOff(g);
            }
            return true;
        }

        void paintRow(boolean alongX, int a, int l, List<Integer> painted) {
            for (int b = l; b < l + ROAD; b++) {
                int x = alongX ? a : b, z = alongX ? b : a;
                if (!in(x) || !in(z) || t[idx(x, z)] != EMPTY) continue;
                t[idx(x, z)] = R;
                painted.add(idx(x, z));
            }
        }

        boolean sideBlocked(boolean alongX, int a, int l) {
            for (int off = 1; off < gap; off++) {
                if (at(alongX, a, l - off) == R || at(alongX, a, l + ROAD - 1 + off) == R) return true;
            }
            return false;
        }

        /** A turning circle at the closed end of a street. */
        void deadEnd(boolean alongX, int s, int last, int l) {
            double ca = last + 0.5 - s * 2.5, cb = l + ROAD / 2.0;
            for (int a = (int) Math.floor(ca - 5); a <= (int) Math.ceil(ca + 5); a++) {
                for (int b = (int) Math.floor(cb - 5); b <= (int) Math.ceil(cb + 5); b++) {
                    double da = a + 0.5 - ca, db = b + 0.5 - cb;
                    if (da * da + db * db > 4.5 * 4.5) continue;
                    int x = alongX ? a : b, z = alongX ? b : a;
                    if (in(x) && in(z) && t[idx(x, z)] == EMPTY) t[idx(x, z)] = R;
                }
            }
            deadEnds.add(alongX ? new int[]{last, l + 2} : new int[]{l + 2, last});
        }

        /** Sidewalk on every empty column within two blocks of a road. */
        void sidewalks() {
            byte[] next = t.clone();
            for (int z = -HALF; z < HALF; z++) {
                for (int x = -HALF; x < HALF; x++) {
                    if (t[idx(x, z)] != EMPTY) continue;
                    search:
                    for (int dz = -2; dz <= 2; dz++)
                        for (int dx = -2; dx <= 2; dx++)
                            if (get(x + dx, z + dz) == R) { next[idx(x, z)] = S; break search; }
                }
            }
            System.arraycopy(next, 0, t, 0, t.length);
        }

        void place(int mx, int mz, Facing f) {
            placed.add(new int[]{mx, mz, f.ordinal()});
            short id = (short) placed.size();
            for (int z = mz; z < mz + LOT; z++)
                for (int x = mx; x < mx + LOT; x++) { t[idx(x, z)] = L; lotOf[idx(x, z)] = id; }
        }

        boolean walkable(int[] c) {
            byte v = get(c[0], c[1]);
            return v == R || v == S;
        }

        boolean fits(int mx, int mz, Facing f) {
            if (!in(mx) || !in(mz) || !in(mx + LOT - 1) || !in(mz + LOT - 1)) return false;
            Lot probe = new Lot(0, LotType.HOUSE, mx, mz, LOT, f);
            if (!walkable(probe.toWorld(9, -1)) || !walkable(probe.toWorld(10, -1))) return false;
            for (int lx = 6; lx <= 13; lx++) if (!walkable(probe.toWorld(lx, -1))) return false;
            for (int z = mz; z < mz + LOT; z++)
                for (int x = mx; x < mx + LOT; x++) if (t[idx(x, z)] != EMPTY) return false;
            return true;
        }

        /**
         * Fit lots against the sidewalks, one facing at a time, scanning along the streets. Which facing goes first
         * decides who gets the corners, so a few seeded orders are tried and the one that fits most lots is kept.
         */
        void packLots() {
            byte[] t0 = t.clone();
            short[] lot0 = lotOf.clone();
            int n0 = placed.size();
            List<Facing> best = null;
            int bestCount = -1;
            for (int attempt = 0; attempt < PACK_TRIES; attempt++) {
                List<Facing> order = new ArrayList<>(List.of(Facing.values()));
                Collections.shuffle(order, rng);
                packIn(order);
                if (placed.size() > bestCount) { bestCount = placed.size(); best = order; }
                System.arraycopy(t0, 0, t, 0, t.length);
                System.arraycopy(lot0, 0, lotOf, 0, lotOf.length);
                placed.subList(n0, placed.size()).clear();
            }
            packIn(best);
        }

        void packIn(List<Facing> order) {
            for (Facing f : order) {
                boolean rows = f == Facing.NORTH || f == Facing.SOUTH;
                for (int o = -HALF; o < HALF; o++) {
                    for (int i = -HALF; i < HALF; i++) {
                        int mx = rows ? i : o, mz = rows ? o : i;
                        if (fits(mx, mz, f)) { place(mx, mz, f); i += LOT - 1; }
                    }
                }
            }
        }

        /** Plaza lots are the first four placed. Sites spread apart (depots out toward the wall), then posts, then houses. */
        LotType[] assignTypes() {
            LotType[] types = new LotType[placed.size()];
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < placed.size(); i++) {
                if (i < 4) types[i] = LotType.PLAZA; else free.add(i);
            }
            Collections.shuffle(free, rng);
            List<Integer> sites = null;
            for (int spacing = MIN_SITE_SPACING; sites == null && spacing >= 0; spacing -= 10) {
                sites = pickSites(free, spacing);
                if (!relaxed) break;
            }
            if (sites == null) return null;
            for (int k = 0; k < sites.size(); k++) types[sites.get(k)] = k < depots ? LotType.DEPOT : LotType.MARKET;
            free.removeAll(sites);
            int posts = Math.max(4, free.size() / 8);
            if (free.size() - posts < (relaxed ? 4 : 30)) return null;
            for (int k = 0; k < free.size(); k++) types[free.get(k)] = k < posts ? LotType.GUARD_POST : LotType.HOUSE;
            return types;
        }

        /** Depots first (out toward the wall if they fit there), then markets, all `spacing` apart; null if they don't fit. */
        List<Integer> pickSites(List<Integer> free, int spacing) {
            List<Integer> sites = new ArrayList<>();
            if (!pick(free, sites, depots, 60, spacing) && !pick(free, sites, depots - sites.size(), 0, spacing)) return null;
            return pick(free, sites, markets, 0, spacing) ? sites : null;
        }

        /** Add up to n lots from the shuffled list that sit at least `out` from the centre and apart from all sites. */
        boolean pick(List<Integer> shuffled, List<Integer> sites, int n, int out, int spacing) {
            int added = 0;
            for (int i : shuffled) {
                if (added == n) break;
                if (sites.contains(i)) continue;
                int[] p = placed.get(i);
                int cx = p[0] + LOT / 2, cz = p[1] + LOT / 2;
                if (Math.max(Math.abs(cx), Math.abs(cz)) < out) continue;
                boolean ok = true;
                for (int j : sites) {
                    int[] q = placed.get(j);
                    if (Math.max(Math.abs(cx - q[0] - LOT / 2), Math.abs(cz - q[1] - LOT / 2)) < spacing) { ok = false; break; }
                }
                if (ok) { sites.add(i); added++; }
            }
            return added == n;
        }

        /**
         * Empty columns left between buildings. Those inside some fully empty 3x3 square form alleys where they
         * touch a walkway (unless they are open ground too big to call an alley); everything else becomes yard.
         */
        void leftovers() {
            boolean[] wide = new boolean[t.length];
            for (int z = -HALF; z + 2 < HALF; z++) {
                for (int x = -HALF; x + 2 < HALF; x++) {
                    boolean all = true;
                    for (int dz = 0; dz < 3 && all; dz++)
                        for (int dx = 0; dx < 3 && all; dx++) all = t[idx(x + dx, z + dz)] == EMPTY;
                    if (!all) continue;
                    for (int dz = 0; dz < 3; dz++) for (int dx = 0; dx < 3; dx++) wide[idx(x + dx, z + dz)] = true;
                }
            }
            boolean[] seen = new boolean[t.length];
            int[] queue = new int[t.length];
            for (int start = 0; start < t.length; start++) {
                if (!wide[start] || seen[start]) continue;
                int head = 0, tail = 0;
                queue[tail++] = start;
                seen[start] = true;
                boolean touches = false;
                while (head < tail) {
                    int c = queue[head++];
                    int x = c % SIZE - HALF, z = c / SIZE - HALF;
                    for (int[] d : DIRS) {
                        int nx = x + d[0], nz = z + d[1];
                        if (!in(nx) || !in(nz)) continue;
                        int n = idx(nx, nz);
                        byte v = t[n];
                        if (v == R || v == S) touches = true;
                        if (wide[n] && !seen[n]) { seen[n] = true; queue[tail++] = n; }
                    }
                }
                byte v = touches && tail <= 600 ? A : Y;
                for (int i = 0; i < tail; i++) t[queue[i]] = v;
            }
            for (int i = 0; i < t.length; i++) if (t[i] == EMPTY) t[i] = Y;
        }

        static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        /** Every walkway column is reachable on foot from the turret. */
        boolean connected() {
            boolean[] seen = new boolean[t.length];
            int[] queue = new int[t.length];
            int head = 0, tail = 0;
            queue[tail++] = idx(0, 0);
            seen[idx(0, 0)] = true;
            while (head < tail) {
                int c = queue[head++];
                int x = c % SIZE - HALF, z = c / SIZE - HALF;
                for (int[] d : DIRS) {
                    int nx = x + d[0], nz = z + d[1];
                    if (!in(nx) || !in(nz)) continue;
                    int n = idx(nx, nz);
                    byte v = t[n];
                    if (!seen[n] && (v == R || v == S || v == A)) { seen[n] = true; queue[tail++] = n; }
                }
            }
            for (int i = 0; i < t.length; i++) {
                byte v = t[i];
                if ((v == R || v == S || v == A) && !seen[i]) return false;
            }
            return true;
        }
    }
}
