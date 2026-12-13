package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompassTest {
    // Minecraft yaw: 0 faces south (+z), 90 faces west (-x); a bigger yaw is a turn to the right.

    @Test
    void straightAheadIsUp() {
        assertEquals("↑", Compass.arrow(0, 10, 0f));     // facing south, threat to the south
    }

    @Test
    void behindIsDown() {
        assertEquals("↓", Compass.arrow(0, -10, 0f));
    }

    @Test
    void rightAndLeftFollowYaw() {
        // facing south, your right hand points west (-x)
        assertEquals("→", Compass.arrow(-10, 0, 0f));
        assertEquals("←", Compass.arrow(10, 0, 0f));
        // facing west (yaw 90), a threat to the north (-z) is on your right
        assertEquals("→", Compass.arrow(0, -10, 90f));
    }

    @Test
    void diagonalsAndWrappedYaw() {
        assertEquals("↗", Compass.arrow(-10, 10, 0f));
        assertEquals("↖", Compass.arrow(10, 10, 0f));
        assertEquals("↑", Compass.arrow(0, 10, 720f));
        assertEquals("↑", Compass.arrow(0, 10, -350f));   // 10° off: still ahead
    }
}
