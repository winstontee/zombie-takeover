package com.zombietakeover.match;

/**
 * The last zombies' frenzy: once only {@link #THRESHOLD} or fewer are left (followers and zombie players), every
 * zombie mob hunts the nearest human on the streets, faster and from anywhere in the city.
 */
public final class Frenzy {
    public static final int THRESHOLD = 15;
    /** Speed bonus, as a multiplier on the total (0.25 = 25 % faster). */
    public static final double SPEED_BONUS = 0.25;
    /** Follow range while frenzied: the whole city. */
    public static final double FOLLOW_RANGE = 256.0;

    private Frenzy() {}

    public static boolean active(int zombies) { return zombies >= 1 && zombies <= THRESHOLD; }

    /** Humans this high or higher are on the streets (or in a house), not down in Level 2's bunker or sewers. */
    public static boolean onStreet(double y, int floorY) { return y >= floorY - 2; }
}
