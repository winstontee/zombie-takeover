package com.zombietakeover.match;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Picks a secret spawn spot: random among those far enough from players and enemies, else the emptiest one. */
public final class SpawnPicker {
    private SpawnPicker() {}

    /**
     * @param spots   candidate {x, z} columns
     * @param players {x, z} of every other player in the match
     * @param enemies {x, z} of mobs on the other side
     */
    public static int[] pick(List<int[]> spots, List<double[]> players, List<double[]> enemies,
                             double minPlayer, double minEnemy, RandomGenerator rng) {
        if (spots.isEmpty()) throw new IllegalArgumentException("no spawn spots");
        List<int[]> ok = new ArrayList<>();
        int[] best = spots.get(0);
        double bestGap = -1;
        for (int[] s : spots) {
            double nearPlayer = nearest(s, players), nearEnemy = nearest(s, enemies);
            if (nearPlayer >= minPlayer && nearEnemy >= minEnemy) ok.add(s);
            double gap = Math.min(nearPlayer, nearEnemy);
            if (gap > bestGap) { bestGap = gap; best = s; }
        }
        return ok.isEmpty() ? best : ok.get(rng.nextInt(ok.size()));
    }

    private static double nearest(int[] s, List<double[]> points) {
        double d = Double.MAX_VALUE;
        for (double[] p : points) d = Math.min(d, Math.hypot(s[0] - p[0], s[1] - p[1]));
        return d;
    }
}
