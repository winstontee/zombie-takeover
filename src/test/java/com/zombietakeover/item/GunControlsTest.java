package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GunControlsTest {
    @Test
    void rightClickOnABlockStillOpensIt() {
        assertFalse(GunControls.cancelsUse(true));
    }

    @Test
    void rightClickAtAirOrAZombieOnlyAims() {
        assertTrue(GunControls.cancelsUse(false));
    }

    @Test
    void leftClickNeverBreaksOrPunches() {
        assertTrue(GunControls.cancelsAttack(true));
        assertTrue(GunControls.cancelsAttack(false));
    }
}
