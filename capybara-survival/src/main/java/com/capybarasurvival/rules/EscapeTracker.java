package com.capybarasurvival.rules;

/** Counts close escapes: a predator came within 4 blocks, and then none was within 16 for 10 seconds. */
public final class EscapeTracker {
    public static final int QUIET_TICKS = 200;
    private boolean inDanger;
    private long lastNear;

    /** Call regularly; returns true once, on the tick an escape completes. */
    public boolean tick(long tick, boolean predatorWithin4, boolean predatorWithin16) {
        if (predatorWithin4) inDanger = true;
        if (predatorWithin4 || predatorWithin16) {
            lastNear = tick;
            return false;
        }
        if (inDanger && tick - lastNear >= QUIET_TICKS) {
            inDanger = false;
            return true;
        }
        return false;
    }

    public void reset() { inDanger = false; }
}
