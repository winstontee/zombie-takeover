package com.zombietakeover.match;

import com.zombietakeover.city.CityLayout;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Level2GuideTest {
    static final int STREET = CityLayout.FLOOR_Y;
    static final int BELOW = CityLayout.FLOOR_Y - 14;
    static final int[] WAREHOUSE = {80, BELOW, 80};
    static final List<int[]> EXITS = List.of(new int[]{10, STREET - 1, 0}, new int[]{60, STREET - 1, 60}, new int[]{-50, STREET - 1, -50});

    @Test
    void survivorsAreSentToTheWarehouseAndShownTheWayDown() {
        Level2Guide.Guide g = Level2Guide.forPlayer(false, 0, STREET, 0, WAREHOUSE, List.of(), EXITS);
        assertEquals(Level2Guide.WAREHOUSE, g.kind());
        assertEquals(80, g.x());
        assertEquals(80, g.z());
        assertTrue(g.under());
        assertTrue(g.hasWayDown(), "on the street with the goal underground");
        assertEquals(10, g.downX(), "the nearest opening to the player");
        assertEquals(0, g.downZ());
    }

    @Test
    void noWayDownWhenAlreadyUnderground() {
        Level2Guide.Guide g = Level2Guide.forPlayer(false, 0, BELOW, 0, WAREHOUSE, List.of(), EXITS);
        assertFalse(g.hasWayDown());
    }

    @Test
    void zombiesAreSentToTheNearestSurvivor() {
        List<double[]> people = List.of(new double[]{100, STREET, 100}, new double[]{-20, BELOW, 5}, new double[]{90, STREET, -90});
        Level2Guide.Guide g = Level2Guide.forPlayer(true, 0, STREET, 0, WAREHOUSE, people, EXITS);
        assertEquals(Level2Guide.SURVIVOR, g.kind());
        assertEquals(-20, g.x());
        assertEquals(5, g.z());
        assertTrue(g.under());
        assertTrue(g.hasWayDown());
    }

    @Test
    void zombieOnTheSameLevelGetsNoWayDown() {
        List<double[]> people = List.of(new double[]{30, STREET, 0});
        Level2Guide.Guide g = Level2Guide.forPlayer(true, 0, STREET, 0, WAREHOUSE, people, EXITS);
        assertFalse(g.under());
        assertFalse(g.hasWayDown());
    }

    @Test
    void zombieUndergroundChasingSomeoneOnTheStreetIsShownTheWayUp() {
        List<double[]> people = List.of(new double[]{30, STREET, 0});
        Level2Guide.Guide g = Level2Guide.forPlayer(true, 55, BELOW, 55, WAREHOUSE, people, EXITS);
        assertTrue(g.hasWayDown(), "the nearest opening works both ways");
        assertEquals(60, g.downX());
    }

    @Test
    void zombieWithNobodyLeftHasNoGoal() {
        assertEquals(Level2Guide.NONE, Level2Guide.forPlayer(true, 0, STREET, 0, WAREHOUSE, List.of(), EXITS).kind());
    }
}
