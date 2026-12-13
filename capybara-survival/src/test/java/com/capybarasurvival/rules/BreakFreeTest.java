package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BreakFreeTest {
    @Test void tooSlowStaysHeld() {
        BreakFree b = new BreakFree();
        for (long t = 0; t <= 70; t += 10) b.press(t);
        assertFalse(b.freed());
    }

    @Test void eightQuickPressesBreakFree() {
        BreakFree b = new BreakFree();
        for (long t = 0; t <= 56; t += 8) b.press(t);
        assertTrue(b.freed());
        assertEquals(1.0f, b.progress(), 1e-6);
    }

    @Test void progressCountsPressesInTheWindow() {
        BreakFree b = new BreakFree();
        b.press(0);
        b.press(5);
        assertEquals(0.25f, b.progress(), 1e-6);
    }

    @Test void releasesWhenHolderGone() {
        BreakFree b = new BreakFree();
        for (int i = 0; i < 5; i++) b.press(i);
        b.reset();
        assertEquals(0f, b.progress(), 1e-6);
        assertFalse(b.freed());
    }
}
