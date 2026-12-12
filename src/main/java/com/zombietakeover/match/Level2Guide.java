package com.zombietakeover.match;

import com.zombietakeover.city.CityLayout;

import java.util.List;

/**
 * Pure: where a Level 2 player's HUD and map point. Survivors are sent to the warehouse; zombies to the nearest
 * survivor. When the goal is on the other level (street vs underground), the nearest opening (hatch, manhole or
 * stair top) is the way there.
 */
public final class Level2Guide {
    public static final int NONE = 0, WAREHOUSE = 1, SURVIVOR = 2;

    private Level2Guide() {}

    public record Guide(int kind, int x, int z, boolean under, boolean hasWayDown, int downX, int downZ) {
        public static final Guide EMPTY = new Guide(NONE, 0, 0, false, false, 0, 0);
    }

    public static boolean underground(double y) {
        return y < CityLayout.FLOOR_Y - 3;
    }

    /**
     * @param survivors {x, y, z} of every living person (computer-controlled or human player)
     * @param exits     {x, y, z} of every opening between the street and the underground
     */
    public static Guide forPlayer(boolean zombie, double px, double py, double pz, int[] warehouse,
                                  List<double[]> survivors, List<int[]> exits) {
        int kind, gx, gz;
        boolean under;
        if (zombie) {
            double[] best = null;
            double bestD = Double.MAX_VALUE;
            for (double[] s : survivors) {
                double d = sq(s[0] - px, s[2] - pz);
                if (d < bestD) { bestD = d; best = s; }
            }
            if (best == null) return Guide.EMPTY;
            kind = SURVIVOR;
            gx = (int) Math.floor(best[0]);
            gz = (int) Math.floor(best[2]);
            under = underground(best[1]);
        } else {
            kind = WAREHOUSE;
            gx = warehouse[0];
            gz = warehouse[2];
            under = underground(warehouse[1]);
        }
        if (under == underground(py) || exits.isEmpty()) return new Guide(kind, gx, gz, under, false, 0, 0);
        int[] door = exits.get(0);
        double doorD = Double.MAX_VALUE;
        for (int[] e : exits) {
            double d = sq(e[0] - px, e[2] - pz);
            if (d < doorD) { doorD = d; door = e; }
        }
        return new Guide(kind, gx, gz, under, true, door[0], door[2]);
    }

    private static double sq(double dx, double dz) { return dx * dx + dz * dz; }
}
