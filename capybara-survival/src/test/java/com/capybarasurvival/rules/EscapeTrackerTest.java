package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EscapeTrackerTest {
    @Test void countsAnEscapeAfterTenQuietSeconds() {
        EscapeTracker e = new EscapeTracker();
        assertFalse(e.tick(0, true, true));
        assertFalse(e.tick(199, false, false));
        assertTrue(e.tick(200, false, false));
        assertFalse(e.tick(201, false, false));
    }

    @Test void aPredatorStillCloseResetsTheClock() {
        EscapeTracker e = new EscapeTracker();
        e.tick(0, true, true);
        e.tick(150, false, true);
        assertFalse(e.tick(200, false, false));
        assertTrue(e.tick(350, false, false));
    }

    @Test void noDangerNoEscape() {
        EscapeTracker e = new EscapeTracker();
        assertFalse(e.tick(500, false, false));
    }
}
