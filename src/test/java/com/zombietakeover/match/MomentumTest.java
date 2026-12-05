package com.zombietakeover.match;

import com.zombietakeover.match.Momentum.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomentumTest {
    private static final int WINDOW = 1200, ONLINE = 900, COOLDOWN = 1200;

    private static Momentum fresh() { return new Momentum(8, WINDOW, ONLINE, COOLDOWN); }

    private static void infect(Momentum m, long tick, int n) {
        for (int i = 0; i < n; i++) m.recordInfection(tick);
    }

    /** Puts a fresh momentum online at the given tick. */
    private static Momentum onlineAt(long tick) {
        Momentum m = fresh();
        infect(m, tick, 8);
        assertEquals(Phase.ONLINE, m.update(tick));
        return m;
    }

    @Test
    void sevenInfectionsStayOffline() {
        Momentum m = fresh();
        infect(m, 100, 7);
        assertEquals(Phase.OFFLINE, m.update(100));
        assertEquals(Phase.OFFLINE, m.phase());
    }

    @Test
    void eighthWithinWindowGoesOnline() {
        Momentum m = fresh();
        for (int i = 0; i < 7; i++) m.recordInfection(i * 150L);
        assertEquals(Phase.OFFLINE, m.update(1050));
        m.recordInfection(1100);
        assertEquals(Phase.ONLINE, m.update(1100));
        assertEquals(ONLINE, m.phaseTicksLeft(1100));
        assertEquals(0, m.recent().length, "going online clears the window");
    }

    @Test
    void oldInfectionsFallOutOfWindow() {
        Momentum m = fresh();
        m.recordInfection(0);
        infect(m, 1220, 7); // 61 s later
        assertEquals(Phase.OFFLINE, m.update(1220));
        assertEquals(7, m.recent().length);
    }

    @Test
    void onlineLastsThenCoolsDown() {
        Momentum m = onlineAt(500);
        assertEquals(Phase.ONLINE, m.update(500 + ONLINE - 1));
        assertEquals(1, m.phaseTicksLeft(500 + ONLINE - 1));
        assertEquals(Phase.COOLDOWN, m.update(500 + ONLINE));
        assertEquals(COOLDOWN, m.phaseTicksLeft(500 + ONLINE));
        assertEquals(Phase.OFFLINE, m.update(500 + ONLINE + COOLDOWN));
        assertEquals(0, m.phaseTicksLeft(500 + ONLINE + COOLDOWN));
    }

    @Test
    void noTriggerDuringCooldown() {
        Momentum m = onlineAt(0);
        infect(m, 100, 20); // while online: not counted
        m.update(ONLINE);
        infect(m, ONLINE + 10, 20); // while cooling: not counted
        assertEquals(Phase.COOLDOWN, m.update(ONLINE + 10));
        assertEquals(0, m.recent().length);
        assertEquals(Phase.OFFLINE, m.update(ONLINE + COOLDOWN), "nothing carried over from the cooldown");
    }

    @Test
    void retriggersAfterCooldownWithFreshInfections() {
        Momentum m = onlineAt(0);
        m.update(ONLINE);
        long back = ONLINE + COOLDOWN;
        assertEquals(Phase.OFFLINE, m.update(back));
        infect(m, back + 5, 8);
        assertEquals(Phase.ONLINE, m.update(back + 5));
    }

    @Test
    void destroyedIsFinal() {
        Momentum m = onlineAt(0);
        m.destroy();
        assertEquals(Phase.DESTROYED, m.phase());
        infect(m, 10, 50);
        assertEquals(Phase.DESTROYED, m.update(10_000));
        assertEquals(0, m.phaseTicksLeft(10_000));
        assertEquals(0, m.recent().length);
    }

    @Test
    void restoreRoundTrips() {
        Momentum m = onlineAt(200);
        m.update(200 + ONLINE); // cooling, ends at 200 + ONLINE + COOLDOWN
        Momentum copy = fresh();
        copy.restore(m.phase(), m.phaseEndsAt(), m.recent());
        assertEquals(Phase.COOLDOWN, copy.phase());
        assertEquals(m.phaseTicksLeft(1500), copy.phaseTicksLeft(1500));
        assertEquals(Phase.OFFLINE, copy.update(200 + ONLINE + COOLDOWN));

        Momentum building = fresh();
        infect(building, 50, 5);
        Momentum copy2 = fresh();
        copy2.restore(building.phase(), building.phaseEndsAt(), building.recent());
        infect(copy2, 60, 3);
        assertEquals(Phase.ONLINE, copy2.update(60), "infections before the restart still count");
    }
}
