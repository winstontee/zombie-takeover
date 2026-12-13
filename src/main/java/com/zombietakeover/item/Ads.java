package com.zombietakeover.item;

/** Aim-down-sights maths shared by client and server. */
public final class Ads {
    public static final int RAISE_TICKS = 4;
    public static final double WALK_PENALTY = -0.3;
    public static final float SPREAD_WHEN_AIMING = 0.4f;

    private Ads() {}

    public static float progress(float prev, boolean aiming) {
        float next = prev + (aiming ? 1f : -1f) / RAISE_TICKS;
        return Math.max(0f, Math.min(1f, next));
    }

    public static float fov(float zoom, float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        float smooth = p * p * (3f - 2f * p);
        return 1f + (zoom - 1f) * smooth;
    }

    public static float spread(float base, boolean aiming) {
        return aiming ? base * SPREAD_WHEN_AIMING : base;
    }
}
