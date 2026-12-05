package com.zombietakeover.entity.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HerdingTest {
    @Test
    void headsForTheMiddleOfTheNearestGroup() {
        double[] dest = Herding.destination(new double[]{0, 0}, List.of(
                new double[]{30, 0}, new double[]{32, 2}, new double[]{34, -2}));
        assertNotNull(dest);
        assertEquals(32, dest[0], 0.01);
        assertEquals(0, dest[1], 0.01);
    }

    @Test
    void ignoresZombiesFarFromTheNearestOne() {
        double[] dest = Herding.destination(new double[]{0, 0}, List.of(
                new double[]{20, 0}, new double[]{22, 0}, new double[]{-40, 0}));
        assertNotNull(dest);
        assertEquals(21, dest[0], 0.01, "the zombie 60 blocks from the group isn't part of it");
    }

    @Test
    void staysPutWhenAlreadyWithTheHerd() {
        assertNull(Herding.destination(new double[]{0, 0}, List.of(new double[]{5, 0}, new double[]{20, 0})));
    }

    @Test
    void wandersAloneWhenNoZombieIsInRange() {
        assertNull(Herding.destination(new double[]{0, 0}, List.of(new double[]{49, 0})));
        assertNull(Herding.destination(new double[]{0, 0}, List.of()));
    }
}
