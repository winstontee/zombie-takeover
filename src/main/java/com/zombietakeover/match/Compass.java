package com.zombietakeover.match;

/** Pure: which way, and how far, along the ground. Minecraft's north is -Z and east is +X. */
public final class Compass {
    private Compass() {}

    private static final String[] EIGHT = {"east", "south_east", "south", "south_west", "west", "north_west", "north", "north_east"};

    /** One of eight lang suffixes ("north", "north_east", ...) for a step of (dx, dz). */
    public static String direction(double dx, double dz) {
        double deg = Math.toDegrees(Math.atan2(dz, dx)); // 0 = east, 90 = south
        int i = (int) Math.floorMod(Math.round(deg / 45.0), 8L);
        return EIGHT[i];
    }

    /** Blocks along the ground, rounded. */
    public static int distance(double dx, double dz) {
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz));
    }
}
