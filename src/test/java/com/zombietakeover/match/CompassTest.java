package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompassTest {
    @Test
    void mainDirectionsFollowMinecraftAxes() {
        // Minecraft: north is -Z, east is +X.
        assertEquals("north", Compass.direction(0, -50));
        assertEquals("south", Compass.direction(0, 50));
        assertEquals("east", Compass.direction(50, 0));
        assertEquals("west", Compass.direction(-50, 0));
    }

    @Test
    void diagonalsBetweenThem() {
        assertEquals("north_east", Compass.direction(40, -40));
        assertEquals("south_west", Compass.direction(-40, 40));
        assertEquals("north_west", Compass.direction(-40, -40));
        assertEquals("south_east", Compass.direction(40, 40));
    }

    @Test
    void mostlyOneWayRoundsToThatWay() {
        assertEquals("east", Compass.direction(100, -20));
        assertEquals("north", Compass.direction(15, -100));
    }

    @Test
    void distanceIgnoresHeight() {
        assertEquals(50, Compass.distance(30, 40));
    }
}
