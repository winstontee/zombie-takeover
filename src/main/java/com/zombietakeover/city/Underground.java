package com.zombietakeover.city;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Level 2's underground, as a pure plan: sewers under every road, the survivors' bunker under a house near a
 * corner (reached through a secret hatch), and a weapons warehouse under the road crossing farthest from it, with
 * stairs up to the street. Cells not in the plan are left as they are (rock below the street).
 */
public final class Underground {
    /** Feet level of the sewers, bunker and warehouse (first air layer). */
    public static final int TUNNEL_Y = CityLayout.FLOOR_Y - 14;
    /** The warehouse interior spans centre ± this on both axes. */
    static final int ROOM_HALF = 15;
    static final int ROOM_HEIGHT = 8;
    static final int BUNKER_HEIGHT = 4;
    /** Ground-floor cell of the bunker house where the hatch goes; nothing stands there. */
    static final int[] HATCH_LOCAL = {12, 11};

    public enum Cell { AIR, FLOOR, WALL, WATER, LIGHT, LADDER, HATCH, MANHOLE, CHEST, STAIR, BED }

    private final Map<Long, Cell> cells;
    private final Map<Long, Facing> facing;
    private final Lot bunkerLot;
    private final int[] bunkerSpawn;
    private final int[] warehouseCentre;
    private final List<int[]> chests;
    private final List<int[]> exits;

    private Underground(Map<Long, Cell> cells, Map<Long, Facing> facing, Lot bunkerLot, int[] bunkerSpawn,
                        int[] warehouseCentre, List<int[]> chests, List<int[]> exits) {
        this.cells = Collections.unmodifiableMap(cells);
        this.facing = Collections.unmodifiableMap(facing);
        this.bunkerLot = bunkerLot;
        this.bunkerSpawn = bunkerSpawn;
        this.warehouseCentre = warehouseCentre;
        this.chests = List.copyOf(chests);
        this.exits = List.copyOf(exits);
    }

    /** Same packing as Minecraft's BlockPos.asLong, so the builder can use BlockPos.of(key). */
    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static int[] unpack(long key) {
        return new int[]{(int) (key >> 38), (int) (key << 52 >> 52), (int) (key << 26 >> 38)};
    }

    public Map<Long, Cell> cells() { return cells; }

    public Lot bunkerLot() { return bunkerLot; }

    /** Feet cell {x, y, z} in the middle of the bunker. */
    public int[] bunkerSpawn() { return bunkerSpawn.clone(); }

    /** Feet cell {x, y, z} in the middle of the warehouse. */
    public int[] warehouseCentre() { return warehouseCentre.clone(); }

    /** Warehouse chest cells {x, y, z}. */
    public List<int[]> chests() { return chests; }

    /** The ways out, {x, y, z} of the opening's block at street level (y = FLOOR_Y - 1): hatch, manholes, stair top. */
    public List<int[]> exits() { return exits; }

    /**
     * Which way a ladder, stair, chest or bed cell faces, in Minecraft's FACING sense: a ladder faces away from the
     * wall it hangs on, a stair faces the way you climb, a chest faces into the room, a bed faces foot to head.
     */
    public Facing ladderFacing(long key) { return facing.get(key); }

    public static Underground plan(CityLayout layout, long seed) {
        return new Planner(layout, new Random(seed ^ 0x5EEDB0B5L)).plan();
    }

    private static final class Planner {
        private final CityLayout layout;
        private final Random rng;
        private final Map<Long, Cell> cells = new HashMap<>(1 << 18);
        private final Map<Long, Facing> facing = new HashMap<>();
        private final List<int[]> chests = new ArrayList<>();
        private final List<int[]> exits = new ArrayList<>();
        private final int[] centres = new int[CityLayout.GRID + 1];
        private int wx, wz;

        Planner(CityLayout layout, Random rng) {
            this.layout = layout;
            this.rng = rng;
            for (int k = 0; k <= CityLayout.GRID; k++) {
                centres[k] = -CityLayout.HALF + k * CityLayout.STRIDE + CityLayout.ROAD / 2;
            }
        }

        Underground plan() {
            final int t = TUNNEL_Y;
            Lot lot = pickBunkerLot();
            int bx0 = lot.minX() + 3, bx1 = lot.minX() + 16, bz0 = lot.minZ() + 3, bz1 = lot.minZ() + 16;
            int[] spawn = {lot.centerX(), t, lot.centerZ()};
            pickWarehouse(spawn);

            int lo = centres[0] - 1, hi = centres[CityLayout.GRID] + 1;
            // Corridor from the bunker toward the city centre, into the sewer under the next road.
            int dir = lot.centerX() < 0 ? 1 : -1;
            int cz = lot.centerZ();
            int cx0 = dir > 0 ? bx1 : lot.minX() - 3, cx1 = dir > 0 ? lot.maxX() + 4 : bx0;

            // 1. Shells: stone-brick floors and walls. 2. Hollow them out. Two passes so rooms and sewers that
            // overlap open into each other instead of walling each other off.
            for (int c : centres) {
                shell(c - 2, c + 2, t - 1, t + 3, lo - 1, hi + 1);
                shell(lo - 1, hi + 1, t - 1, t + 3, c - 2, c + 2);
            }
            shell(bx0 - 1, bx1 + 1, t - 1, t + BUNKER_HEIGHT, bz0 - 1, bz1 + 1);
            shell(cx0, cx1, t - 1, t + 3, cz - 2, cz + 2);
            shell(wx - ROOM_HALF - 1, wx + ROOM_HALF + 1, t - 1, t + ROOM_HEIGHT, wz - ROOM_HALF - 1, wz + ROOM_HALF + 1);

            for (int c : centres) {
                box(c - 1, c + 1, t, t + 2, lo, hi, Cell.AIR);
                box(lo, hi, t, t + 2, c - 1, c + 1, Cell.AIR);
            }
            box(bx0, bx1, t, t + BUNKER_HEIGHT - 1, bz0, bz1, Cell.AIR);
            box(cx0, cx1, t, t + 2, cz - 1, cz + 1, Cell.AIR);
            box(wx - ROOM_HALF, wx + ROOM_HALF, t, t + ROOM_HEIGHT - 1, wz - ROOM_HALF, wz + ROOM_HALF, Cell.AIR);

            // 3. Fittings.
            for (int c : centres) {
                for (int a = lo; a <= hi; a++) {
                    int r = Math.floorMod(a - centres[0], CityLayout.STRIDE);
                    boolean crossing = r <= 1 || r >= CityLayout.STRIDE - 1;
                    if (!crossing && !inRoom(c, a)) { put(c, t - 1, a, Cell.WATER); put(c, t - 2, a, Cell.FLOOR); }
                    if (!crossing && !inRoom(a, c)) { put(a, t - 1, c, Cell.WATER); put(a, t - 2, c, Cell.FLOOR); }
                    if (Math.floorMod(a - centres[0], 8) == 4) {
                        if (!inRoom(c, a)) put(c, t + 3, a, Cell.LIGHT);
                        if (!inRoom(a, c)) put(a, t + 3, c, Cell.LIGHT);
                    }
                }
            }
            for (int dx = -10; dx <= 10; dx += 10) {
                for (int dz = -10; dz <= 10; dz += 10) put(wx + dx, t + ROOM_HEIGHT, wz + dz, Cell.LIGHT);
            }
            for (int x : new int[]{bx0 + 3, bx1 - 3}) {
                for (int z : new int[]{bz0 + 3, bz1 - 3}) put(x, t + BUNKER_HEIGHT, z, Cell.LIGHT);
            }

            // Beds along the bunker's north wall, heads to the wall.
            for (int j = 0; j < 4; j++) {
                int x = bx0 + 2 + 3 * j;
                face(x, t, bz0 + 1, Cell.BED, Facing.NORTH);
                face(x, t, bz0, Cell.BED, Facing.NORTH);
            }

            // Secret hatch: a trapdoor in the house floor over a ladder shaft into the bunker. The ladder hangs on
            // a pillar inside the bunker and on the rock above it.
            int[] h = lot.toWorld(HATCH_LOCAL[0], HATCH_LOCAL[1]);
            box(h[0] + 1, h[0] + 1, t, t + BUNKER_HEIGHT - 1, h[1], h[1], Cell.WALL);
            ladder(h[0], h[1], Facing.WEST);
            put(h[0], CityLayout.FLOOR_Y - 1, h[1], Cell.HATCH);
            exits.add(new int[]{h[0], CityLayout.FLOOR_Y - 1, h[1]});

            // Manholes at every other crossing along both axes, in a nook at one corner of the crossing (the
            // inward corner on the city's edge roads, where the sewer ends).
            int mid = CityLayout.GRID / 2;
            for (int k = 0; k <= CityLayout.GRID; k += 2) {
                for (int m = 0; m <= CityLayout.GRID; m += 2) {
                    if (k == mid && m == mid) continue; // the plaza crossing
                    if (inRoom(centres[k], centres[m])) continue;
                    int sx = k == CityLayout.GRID ? -1 : 1, sz = m == CityLayout.GRID ? -1 : 1;
                    int ax = centres[k] + 2 * sx, az = centres[m] + 2 * sz;
                    ladder(ax, az, sx > 0 ? Facing.WEST : Facing.EAST);
                    put(ax, CityLayout.FLOOR_Y - 1, az, Cell.MANHOLE);
                    exits.add(new int[]{ax, CityLayout.FLOOR_Y - 1, az});
                }
            }

            // Warehouse chests round the walls, clear of the sewer openings in the middle of each wall.
            for (int p : new int[]{-12, -8, -4, 4, 8, 12}) {
                chest(wx + ROOM_HALF, wz + p, Facing.WEST);
                chest(wx - ROOM_HALF, wz + p, Facing.EAST);
                chest(wx + p, wz + ROOM_HALF, Facing.NORTH);
                chest(wx + p, wz - ROOM_HALF, Facing.SOUTH);
            }

            // A 3-wide stair from the warehouse floor up through its ceiling to an opening in the road, heading
            // toward the city centre. Step i is one block higher; the last step is flush with the street.
            int sd = wx > 0 ? -1 : 1;
            Facing up = sd > 0 ? Facing.EAST : Facing.WEST;
            int steps = CityLayout.FLOOR_Y - 1 - (t - 1);
            for (int i = 1; i <= steps; i++) {
                int x = wx + sd * (6 + i);
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = t + i; y <= Math.min(t + i + 2, CityLayout.FLOOR_Y - 1); y++) put(x, y, wz + dz, Cell.AIR);
                    face(x, t - 1 + i, wz + dz, Cell.STAIR, up);
                }
            }
            exits.add(new int[]{wx + sd * (6 + steps), CityLayout.FLOOR_Y - 1, wz});

            return new Underground(cells, facing, lot, spawn, new int[]{wx, t, wz}, chests, exits);
        }

        /** The house nearest a corner the seed picks. */
        private Lot pickBunkerLot() {
            int corner = rng.nextInt(4);
            int sx = (corner & 1) == 0 ? -CityLayout.HALF : CityLayout.HALF;
            int sz = (corner & 2) == 0 ? -CityLayout.HALF : CityLayout.HALF;
            Lot best = null;
            double bestD = Double.MAX_VALUE;
            for (Lot l : layout.lots()) {
                if (l.type() != LotType.HOUSE) continue;
                double d = Math.hypot(l.centerX() - sx, l.centerZ() - sz);
                if (d < bestD) { bestD = d; best = l; }
            }
            if (best == null) throw new IllegalStateException("city has no houses");
            return best;
        }

        /** The inner road crossing farthest from the bunker; inner so the whole room stays under the city. */
        private void pickWarehouse(int[] bunker) {
            double bestD = -1;
            for (int k = 1; k < CityLayout.GRID; k++) {
                for (int m = 1; m < CityLayout.GRID; m++) {
                    double d = Math.hypot(centres[k] - bunker[0], centres[m] - bunker[2]);
                    if (d > bestD) { bestD = d; wx = centres[k]; wz = centres[m]; }
                }
            }
        }

        private boolean inRoom(int x, int z) {
            return Math.abs(x - wx) <= ROOM_HALF + 1 && Math.abs(z - wz) <= ROOM_HALF + 1;
        }

        /** A ladder from the tunnel floor up to just below the street, facing away from the block it hangs on. */
        private void ladder(int x, int z, Facing f) {
            for (int y = TUNNEL_Y; y <= CityLayout.FLOOR_Y - 2; y++) face(x, y, z, Cell.LADDER, f);
        }

        private void chest(int x, int z, Facing f) {
            face(x, TUNNEL_Y, z, Cell.CHEST, f);
            chests.add(new int[]{x, TUNNEL_Y, z});
        }

        private void shell(int x0, int x1, int y0, int y1, int z0, int z1) {
            box(x0, x1, y0, y0, z0, z1, Cell.FLOOR);
            box(x0, x1, y0 + 1, y1, z0, z1, Cell.WALL);
        }

        private void box(int x0, int x1, int y0, int y1, int z0, int z1, Cell c) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) put(x, y, z, c);
                }
            }
        }

        private void put(int x, int y, int z, Cell c) {
            long k = key(x, y, z);
            cells.put(k, c);
            facing.remove(k);
        }

        private void face(int x, int y, int z, Cell c, Facing f) {
            long k = key(x, y, z);
            cells.put(k, c);
            facing.put(k, f);
        }
    }
}
