package com.zombietakeover.match;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;

import java.util.HashMap;
import java.util.Map;

/** The rules of a match, free of Minecraft types: timer, supply sites, win and loss. */
public final class MatchState {
    /** Which side won. */
    public enum Result { NONE, ZOMBIES, HUMANS }

    /** Guards hold fire on the zombie player for the first 30 seconds. */
    public static final int HEAD_START_TICKS = 30 * 20;

    private final Map<Integer, LotType> siteTypes = new HashMap<>();
    private final Map<Integer, Integer> cratesLeft = new HashMap<>();
    private boolean started;
    private int ticksLeft;
    private int totalTicks;
    private Result result = Result.NONE;
    /** 1, or 2 once the survivors have gone underground to retake the city. */
    private int level = 1;
    /** The current level ended because its timer ran out (not a wipe-out). */
    private boolean endedOnTime;
    private Result level1Winner = Result.ZOMBIES;

    private MatchState() {}

    public static MatchState create(CityLayout layout, int ticks) {
        MatchState s = new MatchState();
        for (Lot lot : layout.lots()) {
            if (!lot.isSupplySite()) continue;
            s.siteTypes.put(lot.index(), lot.type());
            s.cratesLeft.put(lot.index(), layout.crates(lot).size());
        }
        s.ticksLeft = ticks;
        s.totalTicks = ticks;
        return s;
    }

    public void start() { started = true; }

    public boolean started() { return started; }

    public int ticksLeft() { return ticksLeft; }

    public Result result() { return result; }

    public int totalTicks() { return totalTicks; }

    public int elapsedTicks() { return totalTicks - ticksLeft; }

    public boolean inHeadStart() { return started && !finished() && elapsedTicks() < HEAD_START_TICKS; }

    public boolean finished() { return result != Result.NONE; }

    public int level() { return level; }

    public boolean endedOnTime() { return endedOnTime; }

    /** Every Level 1 ending, whoever won, goes on to Level 2. */
    public boolean qualifiesForLevel2() {
        return level == 1 && finished();
    }

    /** Who won Level 1; in Level 2 they win again if the other side's comeback runs out of time. */
    public Result level1Winner() { return level1Winner; }

    /** Players come back in Level 2 on the side that lost Level 1. */
    public Team level2PlayerTeam() {
        return level1Winner == Result.HUMANS ? Team.ZOMBIE : Team.HUMAN;
    }

    public void restoreLevel1Winner(Result r) { level1Winner = r == Result.HUMANS ? Result.HUMANS : Result.ZOMBIES; }

    /** The losing side's comeback: a fresh timer, and the win and loss rules of Level 2. */
    public void startLevel2(int ticks) {
        level1Winner = result == Result.HUMANS ? Result.HUMANS : Result.ZOMBIES;
        level = 2;
        result = Result.NONE;
        endedOnTime = false;
        ticksLeft = ticks;
        totalTicks = ticks;
    }

    /** Advances one tick. Zombies includes the player. */
    public Result tick(int zombies, int humans) {
        return tick(zombies, humans, true);
    }

    /**
     * @param countsReliable false while entities may still be loading (just after start or a world load);
     *                       then only the timer running out can end the match.
     */
    public Result tick(int zombies, int humans, boolean countsReliable) {
        if (!started || finished()) return result;
        ticksLeft = Math.max(0, ticksLeft - 1);
        if (humans == 0 && countsReliable) result = Result.ZOMBIES;
        else if (zombies == 0 && countsReliable) result = Result.HUMANS;
        else if (ticksLeft == 0) {
            endedOnTime = true;
            // Level 2 must be won outright: if the comeback runs out of time, Level 1's winners win again.
            result = level == 2 ? level1Winner : zombies > humans ? Result.ZOMBIES : Result.HUMANS;
        }
        return result;
    }

    /** A zombie player died; {@code otherZombies} = zombie mobs plus other living zombie players. */
    public Result onZombiePlayerDeath(int otherZombies) {
        if (started && !finished() && otherZombies == 0) result = Result.HUMANS;
        return result;
    }

    /** @return true if this broke the site's last crate. */
    public boolean onCrateBroken(int lotIndex) {
        Integer left = cratesLeft.get(lotIndex);
        if (left == null || left == 0) return false;
        cratesLeft.put(lotIndex, left - 1);
        return left - 1 == 0;
    }

    /** Crates still standing at a market or depot. */
    public int cratesLeft(int lotIndex) { return cratesLeft.getOrDefault(lotIndex, 0); }

    public boolean hasFallen(int lotIndex) {
        return cratesLeft.getOrDefault(lotIndex, 1) == 0;
    }

    public int sitesTotal(LotType type) {
        return (int) siteTypes.values().stream().filter(t -> t == type).count();
    }

    public int sitesLeft(LotType type) {
        return (int) siteTypes.entrySet().stream()
                .filter(e -> e.getValue() == type && cratesLeft.get(e.getKey()) > 0).count();
    }

    public double ammoFraction() { return ammoFraction(sitesLeft(LotType.DEPOT), sitesTotal(LotType.DEPOT)); }

    public static int reinforcementSize(int base, int marketsLeft, int marketsTotal) {
        if (marketsLeft <= 0 || marketsTotal <= 0 || base <= 0) return 0;
        return Math.max(1, base * marketsLeft / marketsTotal);
    }

    public static double ammoFraction(int depotsLeft, int depotsTotal) {
        return depotsTotal <= 0 ? 0.0 : (double) depotsLeft / depotsTotal;
    }

    // --- persistence helpers ---
    public Map<Integer, Integer> cratesLeftView() { return Map.copyOf(cratesLeft); }

    public void restore(boolean started, int ticksLeft, int totalTicks, Result result, Map<Integer, Integer> cratesLeft,
                        int level, boolean endedOnTime) {
        restore(started, ticksLeft, totalTicks, result, cratesLeft);
        this.level = level == 2 ? 2 : 1;
        this.endedOnTime = endedOnTime;
    }

    public void restore(boolean started, int ticksLeft, int totalTicks, Result result, Map<Integer, Integer> cratesLeft) {
        this.started = started;
        this.ticksLeft = ticksLeft;
        this.totalTicks = Math.max(totalTicks, ticksLeft);
        this.result = result;
        cratesLeft.forEach((k, v) -> { if (this.cratesLeft.containsKey(k)) this.cratesLeft.put(k, v); });
    }
}
