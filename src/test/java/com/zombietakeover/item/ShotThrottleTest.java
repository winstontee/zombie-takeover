package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShotThrottleTest {
    @Test
    void firstShotAlwaysShows() {
        assertTrue(new ShotThrottle().allow(7, 100, 4));
    }

    @Test
    void shotsInsideTheIntervalAreDropped() {
        ShotThrottle t = new ShotThrottle();
        assertTrue(t.allow(7, 100, 4));
        assertFalse(t.allow(7, 101, 4));
        assertFalse(t.allow(7, 103, 4));
        assertTrue(t.allow(7, 104, 4));
    }

    @Test
    void eachShooterHasItsOwnClock() {
        ShotThrottle t = new ShotThrottle();
        assertTrue(t.allow(1, 100, 4));
        assertTrue(t.allow(2, 100, 4));
    }

    @Test
    void intervalOfOneLetsEveryTickThrough() {
        ShotThrottle t = new ShotThrottle();
        assertTrue(t.allow(1, 100, 1));
        assertTrue(t.allow(1, 101, 1));
    }

    @Test
    void aNewWorldClockStartingLowerStillWorks() {
        ShotThrottle t = new ShotThrottle();
        assertTrue(t.allow(1, 5000, 4));
        assertTrue(t.allow(1, 10, 4));
    }

    @Test
    void staysSmallWithManyShooters() {
        ShotThrottle t = new ShotThrottle();
        for (int i = 0; i < 5000; i++) t.allow(i, i, 4);
        assertTrue(t.size() <= ShotThrottle.MAX_TRACKED);
    }
}
