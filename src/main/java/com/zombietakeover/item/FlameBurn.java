package com.zombietakeover.item;

/**
 * The flamethrower's burn on one target: lit, it lasts {@link #TICKS} and hurts every {@link #PULSE} ticks, enough
 * to kill a 20-health zombie in 3 seconds. Lighting it again refreshes the time without restarting the pulses, so
 * non-stop spraying kills just as fast.
 */
public final class FlameBurn {
    public static final int TICKS = 60;
    public static final int PULSE = 10;
    /** Six pulses in 3 seconds: 21 damage. */
    public static final float PULSE_DAMAGE = 3.5f;

    private int left, age;

    public void light() {
        if (left <= 0) age = 0;
        left = TICKS;
    }

    public boolean burning() { return left > 0; }

    /** Advances one tick; returns the damage to deal this tick (0 between pulses or once out). */
    public float tick() {
        if (left <= 0) return 0f;
        left--;
        age++;
        return age % PULSE == 0 ? PULSE_DAMAGE : 0f;
    }
}
