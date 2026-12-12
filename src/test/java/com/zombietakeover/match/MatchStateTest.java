package com.zombietakeover.match;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import org.junit.jupiter.api.Test;

import static com.zombietakeover.match.MatchState.Result.*;
import static org.junit.jupiter.api.Assertions.*;

class MatchStateTest {
    private final CityLayout layout = CityLayout.generate(5L, 3, 4);

    private MatchState started(int ticks) {
        MatchState s = MatchState.create(layout, ticks);
        s.start();
        return s;
    }

    @Test
    void timerEndWithMoreZombiesIsZombieWin() {
        MatchState s = started(2);
        assertEquals(NONE, s.tick(10, 5));
        assertEquals(ZOMBIES, s.tick(10, 5));
    }

    @Test
    void timerEndWithEqualCountsIsHumanWin() {
        MatchState s = started(1);
        assertEquals(HUMANS, s.tick(5, 5));
    }

    @Test
    void infectingEveryoneWinsEarly() {
        MatchState s = started(1000);
        assertEquals(ZOMBIES, s.tick(3, 0));
        assertEquals(ZOMBIES, s.result());
    }

    @Test
    void resultIsFinalAndTimerStops() {
        MatchState s = started(1);
        s.tick(1, 5);
        int left = s.ticksLeft();
        assertEquals(HUMANS, s.tick(100, 0));
        assertEquals(left, s.ticksLeft());
    }

    @Test
    void notStartedDoesNothing() {
        MatchState s = MatchState.create(layout, 1);
        assertEquals(NONE, s.tick(0, 0));
        assertEquals(1, s.ticksLeft());
    }

    @Test
    void lastZombieDyingIsHumanWin() {
        assertEquals(HUMANS, started(100).onZombiePlayerDeath(0));
    }

    @Test
    void zombiePlayerDeathWithOtherZombiesContinues() {
        MatchState s = started(100);
        assertEquals(NONE, s.onZombiePlayerDeath(3));
        assertEquals(NONE, s.result());
    }

    @Test
    void wipingOutTheZombiesIsHumanWin() {
        MatchState s = started(1000);
        assertEquals(NONE, s.tick(0, 10, false), "not while counts are unreliable");
        assertEquals(HUMANS, s.tick(0, 10, true));
    }

    @Test
    void siteFallsWhenItsLastCrateBreaks() {
        MatchState s = started(100);
        Lot depot = layout.lots().stream().filter(l -> l.type() == LotType.DEPOT).findFirst().orElseThrow();
        int crates = layout.crates(depot).size();
        assertEquals(4, s.sitesLeft(LotType.DEPOT));
        for (int i = 0; i < crates - 1; i++) assertFalse(s.onCrateBroken(depot.index()));
        assertTrue(s.onCrateBroken(depot.index()));
        assertFalse(s.onCrateBroken(depot.index()), "already fallen");
        assertEquals(3, s.sitesLeft(LotType.DEPOT));
        assertEquals(4, s.sitesTotal(LotType.DEPOT));
        assertTrue(s.hasFallen(depot.index()));
    }

    @Test
    void crateOnNonSiteLotIsIgnored() {
        MatchState s = started(100);
        Lot house = layout.lots().stream().filter(l -> l.type() == LotType.HOUSE).findFirst().orElseThrow();
        assertFalse(s.onCrateBroken(house.index()));
    }

    @Test
    void reinforcementsShrinkAsMarketsFall() {
        assertEquals(4, MatchState.reinforcementSize(4, 3, 3));
        assertEquals(2, MatchState.reinforcementSize(4, 2, 3));
        assertEquals(1, MatchState.reinforcementSize(4, 1, 3));
        assertEquals(0, MatchState.reinforcementSize(4, 0, 3));
    }

    @Test
    void ammoFractionTracksDepots() {
        assertEquals(1.0, MatchState.ammoFraction(4, 4));
        assertEquals(0.25, MatchState.ammoFraction(1, 4));
        assertEquals(0.0, MatchState.ammoFraction(0, 4));
    }

    @Test
    void unreliableCountsNeverEndTheMatchEarly() {
        MatchState s = started(100);
        assertEquals(NONE, s.tick(1, 0, false));
        assertEquals(99, s.ticksLeft());
        assertEquals(ZOMBIES, s.tick(1, 0, true));
    }

    @Test
    void timerEndDecidesEvenWithUnreliableCounts() {
        MatchState s = started(1);
        assertEquals(ZOMBIES, s.tick(5, 0, false));
    }

    @Test
    void headStartShieldsThePlayerForThirtySeconds() {
        MatchState s = started(10_000);
        assertTrue(s.inHeadStart());
        for (int i = 0; i < MatchState.HEAD_START_TICKS; i++) s.tick(1, 5);
        assertFalse(s.inHeadStart());
        assertEquals(MatchState.HEAD_START_TICKS, s.elapsedTicks());
    }

    @Test
    void headStartOnlyWhileRunning() {
        assertFalse(MatchState.create(layout, 10_000).inHeadStart(), "not started");
    }

    @Test
    void restoreKeepsElapsedTime() {
        MatchState s = MatchState.create(layout, 1000);
        s.restore(true, 400, 1000, NONE, java.util.Map.of());
        assertEquals(600, s.elapsedTicks());
        assertFalse(s.inHeadStart());
    }

    // ---- Level 2 ----

    @Test
    void level2FollowsEveryLevel1Ending() {
        MatchState timer = started(1);
        assertEquals(ZOMBIES, timer.tick(10, 5));
        assertTrue(timer.qualifiesForLevel2());

        MatchState wipe = started(1000);
        assertEquals(ZOMBIES, wipe.tick(10, 0));
        assertTrue(wipe.qualifiesForLevel2(), "a wipe-out still goes on to Level 2");

        MatchState humans = started(1);
        assertEquals(HUMANS, humans.tick(3, 5));
        assertTrue(humans.qualifiesForLevel2(), "a human win goes on to Level 2 too");

        MatchState running = started(1000);
        running.tick(3, 5);
        assertFalse(running.qualifiesForLevel2(), "not while Level 1 is still running");
    }

    @Test
    void playersComeBackOnTheSideThatLost() {
        MatchState z = started(1);
        z.tick(10, 5);
        z.startLevel2(300);
        assertEquals(ZOMBIES, z.level1Winner());
        assertEquals(Team.HUMAN, z.level2PlayerTeam());

        MatchState h = started(1);
        h.tick(3, 5);
        h.startLevel2(300);
        assertEquals(HUMANS, h.level1Winner());
        assertEquals(Team.ZOMBIE, h.level2PlayerTeam());
    }

    @Test
    void level2TimerOutGoesToTheLevel1Winner() {
        MatchState s = started(1);
        s.tick(3, 5);
        s.startLevel2(2);
        assertEquals(NONE, s.tick(50, 10));
        assertEquals(HUMANS, s.tick(50, 10), "the zombies' comeback failed: the humans hold on");
    }

    @Test
    void level1WinnerPersists() {
        MatchState s = MatchState.create(layout, 100);
        s.restore(true, 50, 100, NONE, java.util.Map.of(), 2, false);
        s.restoreLevel1Winner(HUMANS);
        assertEquals(Team.ZOMBIE, s.level2PlayerTeam());
    }

    @Test
    void startingLevel2ResetsTheResultAndTimer() {
        MatchState s = started(1);
        s.tick(10, 5);
        s.startLevel2(300);
        assertEquals(2, s.level());
        assertEquals(NONE, s.result());
        assertFalse(s.finished());
        assertEquals(300, s.ticksLeft());
        assertFalse(s.qualifiesForLevel2(), "there is no level 3");
    }

    @Test
    void level2TimerOutIsZombieWinEvenWhenOutnumbered() {
        MatchState s = started(1);
        s.tick(10, 5);
        s.startLevel2(2);
        assertEquals(NONE, s.tick(10, 50));
        assertEquals(ZOMBIES, s.tick(10, 50));
        assertFalse(s.qualifiesForLevel2());
    }

    @Test
    void level2WipeOutIsHumanWin() {
        MatchState s = started(1);
        s.tick(10, 5);
        s.startLevel2(1000);
        assertEquals(HUMANS, s.tick(0, 3));
    }

    @Test
    void level2HumansGoneIsZombieWin() {
        MatchState s = started(1);
        s.tick(10, 5);
        s.startLevel2(1000);
        assertEquals(ZOMBIES, s.tick(7, 0));
    }

    @Test
    void level2Persists() {
        MatchState s = MatchState.create(layout, 100);
        s.restore(true, 50, 100, NONE, java.util.Map.of(), 2, false);
        assertEquals(2, s.level());
        assertEquals(50, s.ticksLeft());
    }
}
