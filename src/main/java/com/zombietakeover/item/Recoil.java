package com.zombietakeover.item;

/** Pure: how far a gun has kicked back (0..1), {@code ticks} after it fired: snaps back within half a tick, settles by 6. */
public final class Recoil {
    public static final float SETTLE_TICKS = 6f;

    private Recoil() {}

    public static float kick(float ticks) {
        if (ticks < 0f || ticks >= SETTLE_TICKS) return 0f;
        if (ticks <= 1f) return Math.min(1f, ticks * 2f);
        float t = (ticks - 1f) / (SETTLE_TICKS - 1f);
        return (1f - t) * (1f - t);
    }
}
