package com.zombietakeover.match;

/**
 * Level 2's starving zombies: every 15 seconds without infecting someone a zombie loses 1 health, down to a floor.
 * The floor keeps them alive but weak, so the humans still have to go and finish them; hiding can't win.
 */
public final class Hunger {
    public static final float FLOOR_HP = 6f;
    public static final int INTERVAL_TICKS = 15 * 20;

    private Hunger() {}

    /** Health after one pang of hunger. */
    public static float drained(float health) {
        return health <= FLOOR_HP ? health : Math.max(FLOOR_HP, health - 1f);
    }

    /** True when a zombie that last fed this many ticks ago feels a pang. */
    public static boolean due(long ticksSinceFed) {
        return ticksSinceFed >= INTERVAL_TICKS;
    }
}
