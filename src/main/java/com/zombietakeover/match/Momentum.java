package com.zombietakeover.match;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * When the zombies are on a roll: enough infections inside a time window switch the antidote turret online for a
 * while, then it cools down before it can trigger again. Ticks are match ticks. Free of Minecraft types.
 */
public final class Momentum {
    public enum Phase { OFFLINE, ONLINE, COOLDOWN, DESTROYED }

    private final int trigger, windowTicks, onlineTicks, cooldownTicks;
    private final Deque<Long> recent = new ArrayDeque<>();
    private Phase phase = Phase.OFFLINE;
    private long phaseEndsAt;

    public Momentum(int trigger, int windowTicks, int onlineTicks, int cooldownTicks) {
        this.trigger = trigger;
        this.windowTicks = windowTicks;
        this.onlineTicks = onlineTicks;
        this.cooldownTicks = cooldownTicks;
    }

    /** Infections only build momentum while the turret is offline. */
    public void recordInfection(long tick) {
        if (phase == Phase.OFFLINE) recent.addLast(tick);
    }

    public Phase update(long tick) {
        switch (phase) {
            case OFFLINE -> {
                while (!recent.isEmpty() && recent.peekFirst() <= tick - windowTicks) recent.removeFirst();
                if (recent.size() >= trigger) {
                    phase = Phase.ONLINE;
                    phaseEndsAt = tick + onlineTicks;
                    recent.clear();
                }
            }
            case ONLINE -> {
                if (tick >= phaseEndsAt) {
                    phase = Phase.COOLDOWN;
                    phaseEndsAt += cooldownTicks;
                }
            }
            case COOLDOWN -> {
                if (tick >= phaseEndsAt) phase = Phase.OFFLINE;
            }
            case DESTROYED -> { }
        }
        return phase;
    }

    public Phase phase() { return phase; }

    public int phaseTicksLeft(long tick) {
        return phase == Phase.ONLINE || phase == Phase.COOLDOWN ? (int) Math.max(0, phaseEndsAt - tick) : 0;
    }

    public void destroy() {
        phase = Phase.DESTROYED;
        recent.clear();
    }

    // --- persistence ---
    public long phaseEndsAt() { return phaseEndsAt; }

    public long[] recent() { return recent.stream().mapToLong(Long::longValue).toArray(); }

    public void restore(Phase phase, long phaseEndsAt, long[] recent) {
        this.phase = phase;
        this.phaseEndsAt = phaseEndsAt;
        this.recent.clear();
        for (long t : recent) this.recent.addLast(t);
    }
}
