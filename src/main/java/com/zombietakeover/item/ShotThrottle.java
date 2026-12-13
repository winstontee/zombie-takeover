package com.zombietakeover.item;

import java.util.HashMap;
import java.util.Map;

/** Drops shot effects that come faster than a gun's interval, so a flamethrower held down doesn't flood the network. */
public final class ShotThrottle {
    public static final int MAX_TRACKED = 1024;
    private final Map<Integer, Long> last = new HashMap<>();

    public boolean allow(int shooterId, long tick, int intervalTicks) {
        Long prev = last.get(shooterId);
        if (prev != null && tick >= prev && tick - prev < intervalTicks) return false;
        if (last.size() >= MAX_TRACKED) last.clear();
        last.put(shooterId, tick);
        return true;
    }

    public int size() { return last.size(); }
}
