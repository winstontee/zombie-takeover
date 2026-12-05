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
    void timerEndWithMoreZombiesWins() {
        MatchState s = started(2);
        assertEquals(NONE, s.tick(10, 5));
        assertEquals(WIN, s.tick(10, 5));
    }

    @Test
    void timerEndWithEqualCountsLoses() {
        MatchState s = started(1);
        assertEquals(LOSS, s.tick(5, 5));
    }

    @Test
    void infectingEveryoneWinsEarly() {
        MatchState s = started(1000);
        assertEquals(WIN, s.tick(3, 0));
        assertEquals(WIN, s.result());
    }

    @Test
    void resultIsFinalAndTimerStops() {
        MatchState s = started(1);
        s.tick(1, 5);
        int left = s.ticksLeft();
        assertEquals(LOSS, s.tick(100, 0));
        assertEquals(left, s.ticksLeft());
    }

    @Test
    void notStartedDoesNothing() {
        MatchState s = MatchState.create(layout, 1);
        assertEquals(NONE, s.tick(0, 0));
        assertEquals(1, s.ticksLeft());
    }

    @Test
    void playerDeathWithoutFollowersLoses() {
        assertEquals(LOSS, started(100).onPlayerDeath(0));
    }

    @Test
    void playerDeathWithFollowersContinues() {
        MatchState s = started(100);
        assertEquals(NONE, s.onPlayerDeath(3));
        assertEquals(NONE, s.result());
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
        assertEquals(NONE, s.tick(0, 0, false));
        assertEquals(99, s.ticksLeft());
        assertEquals(WIN, s.tick(1, 0, true));
    }

    @Test
    void timerEndDecidesEvenWithUnreliableCounts() {
        MatchState s = started(1);
        assertEquals(WIN, s.tick(5, 0, false));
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
}
