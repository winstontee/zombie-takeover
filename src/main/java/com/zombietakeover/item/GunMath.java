package com.zombietakeover.item;

import java.util.ArrayList;
import java.util.List;

/** The numbers behind the four Level 2 guns, kept free of Minecraft so they can be tested. */
public final class GunMath {
    public static final int MINIGUN_SPIN_UP = 20;
    public static final int MINIGUN_INTERVAL = 2;
    public static final float MINIGUN_DAMAGE = 4f;
    public static final int MINIGUN_SHOTS_PER_CELL = 4;

    public static final int ROCKET_CELLS = 3;
    public static final float ROCKET_DAMAGE = 16f;
    public static final float ROCKET_EDGE_DAMAGE = 4f;
    public static final double ROCKET_RADIUS = 4.0;

    public static final int TESLA_CELLS = 2;
    public static final float TESLA_DAMAGE = 10f;
    /** Zombies hit in total, the first one included. */
    public static final int TESLA_LINKS = 5;
    public static final double TESLA_HOP = 6.0;

    public static final int AUTO_SHOTGUN_INTERVAL = 6;
    public static final int AUTO_SHOTGUN_CELLS = 1;

    private GunMath() {}

    /** Fires on this tick of holding the trigger: after the spin-up, every other tick. */
    public static boolean minigunFires(int ticksHeld) {
        return ticksHeld >= MINIGUN_SPIN_UP && (ticksHeld - MINIGUN_SPIN_UP) % MINIGUN_INTERVAL == 0;
    }

    /** Shot number {@code shot} (from 0) of a burst takes a cell: the first, then every fourth. */
    public static boolean minigunUsesCell(int shot) {
        return shot % MINIGUN_SHOTS_PER_CELL == 0;
    }

    /** Rocket blast damage at {@code distance} from the centre: 16 there, 4 at the edge, nothing beyond. */
    public static float rocketDamage(double distance) {
        if (distance > ROCKET_RADIUS) return 0f;
        return (float) (ROCKET_DAMAGE - (ROCKET_DAMAGE - ROCKET_EDGE_DAMAGE) * distance / ROCKET_RADIUS);
    }

    /**
     * The order lightning jumps through {@code points} ({x, y, z} each), starting at {@code first}: each hop goes to
     * the nearest point not yet hit within {@link #TESLA_HOP} of the last, up to {@link #TESLA_LINKS} in all.
     */
    public static List<Integer> teslaChain(double[][] points, int first) {
        List<Integer> chain = new ArrayList<>();
        boolean[] hit = new boolean[points.length];
        int at = first;
        while (at >= 0 && chain.size() < TESLA_LINKS) {
            chain.add(at);
            hit[at] = true;
            int next = -1;
            double best = TESLA_HOP * TESLA_HOP;
            for (int i = 0; i < points.length; i++) {
                if (hit[i]) continue;
                double dx = points[i][0] - points[at][0], dy = points[i][1] - points[at][1], dz = points[i][2] - points[at][2];
                double d = dx * dx + dy * dy + dz * dz;
                if (d <= best) { best = d; next = i; }
            }
            at = next;
        }
        return chain;
    }

    /** The auto shotgun blasts on the first tick of holding, then every six ticks. */
    public static boolean autoShotgunFires(int ticksHeld) {
        return ticksHeld % AUTO_SHOTGUN_INTERVAL == 0;
    }
}
