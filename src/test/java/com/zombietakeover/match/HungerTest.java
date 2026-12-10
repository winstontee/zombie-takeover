package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HungerTest {
    @Test
    void drainsOneHealthAtATime() {
        assertEquals(19f, Hunger.drained(20f));
    }

    @Test
    void hungerStopsAtTheFloor() {
        assertEquals(Hunger.FLOOR_HP, Hunger.drained(Hunger.FLOOR_HP));
        assertEquals(Hunger.FLOOR_HP, Hunger.drained(Hunger.FLOOR_HP + 0.5f));
        assertEquals(3f, Hunger.drained(3f), "a zombie already below the floor is not healed");
    }

    @Test
    void dueEveryFifteenSeconds() {
        assertFalse(Hunger.due(0));
        assertFalse(Hunger.due(299));
        assertTrue(Hunger.due(300));
        assertEquals(300, Hunger.INTERVAL_TICKS);
    }
}
