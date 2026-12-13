package com.capybarasurvival.rules;

import java.util.ArrayDeque;

/** The anaconda's grip: mash jump enough times inside a short window to break free. */
public final class BreakFree {
    private final int needed, window;
    private final ArrayDeque<Long> presses = new ArrayDeque<>();
    private boolean freed;

    public BreakFree() { this(8, 60); }

    public BreakFree(int pressesNeeded, int windowTicks) {
        this.needed = pressesNeeded;
        this.window = windowTicks;
    }

    public void press(long tick) {
        presses.addLast(tick);
        while (!presses.isEmpty() && presses.peekFirst() <= tick - window) presses.removeFirst();
        if (presses.size() >= needed) freed = true;
    }

    public boolean freed() { return freed; }

    public float progress() { return freed ? 1f : Math.min(1f, presses.size() / (float) needed); }

    public void reset() {
        presses.clear();
        freed = false;
    }
}
