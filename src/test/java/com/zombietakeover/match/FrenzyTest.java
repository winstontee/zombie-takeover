package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The last 15 zombies frenzy; only humans on the street level are hunted. */
class FrenzyTest {
    @Test
    void startsAtFifteenZombiesAndNotAtZero() {
        assertTrue(Frenzy.active(15));
        assertTrue(Frenzy.active(1));
        assertFalse(Frenzy.active(16));
        assertFalse(Frenzy.active(0));
    }

    @Test
    void huntsOnlyOnTheStreetNotInTheBunker() {
        assertTrue(Frenzy.onStreet(-60, -60));
        assertTrue(Frenzy.onStreet(-55, -60));
        assertFalse(Frenzy.onStreet(-75, -60));
    }
}
