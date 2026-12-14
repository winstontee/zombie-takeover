package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A zombie the flamethrower lights burns to death in 3 seconds (a 20-health zombie follower). */
class FlameBurnTest {
    static final float ZOMBIE_HEALTH = 20f;

    @Test
    void litOnceKillsAZombieWithinThreeSeconds() {
        FlameBurn b = new FlameBurn();
        b.light();
        float dealt = 0;
        for (int t = 0; t < 60; t++) dealt += b.tick();
        assertTrue(dealt >= ZOMBIE_HEALTH, "dealt " + dealt);
    }

    @Test
    void sprayingNonStopStillKillsWithinThreeSeconds() {
        FlameBurn b = new FlameBurn();
        float dealt = 0;
        for (int t = 0; t < 60; t++) {
            if (t % 2 == 0) b.light();
            dealt += b.tick();
        }
        assertTrue(dealt >= ZOMBIE_HEALTH, "dealt " + dealt);
    }

    @Test
    void goesOutAfterThreeSecondsUnlessLitAgain() {
        FlameBurn b = new FlameBurn();
        b.light();
        for (int t = 0; t < 60; t++) b.tick();
        assertFalse(b.burning());
        assertEquals(0f, b.tick());
    }
}
