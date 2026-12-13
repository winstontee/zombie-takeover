package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PredatorCapsTest {
    private static int sum(Map<PredatorKind, Integer> m) { return m.values().stream().mapToInt(i -> i).sum(); }

    @Test void dayOne() {
        var c = PredatorCaps.caps(1);
        assertEquals(1, c.get(PredatorKind.JAGUAR));
        assertEquals(1, c.get(PredatorKind.PUMA));
        assertEquals(2, c.get(PredatorKind.CAIMAN));
        assertEquals(1, c.get(PredatorKind.ANACONDA));
        assertEquals(5, sum(c));
    }

    @Test void dayTwoIsStillTheStart() { assertEquals(5, sum(PredatorCaps.caps(2))); }

    @Test void dayThreeAddsAJaguar() {
        assertEquals(2, PredatorCaps.caps(3).get(PredatorKind.JAGUAR));
        assertEquals(6, sum(PredatorCaps.caps(3)));
    }

    @Test void dayFiveAddsACaiman() { assertEquals(3, PredatorCaps.caps(5).get(PredatorKind.CAIMAN)); }

    @Test void capsAtDouble() { assertEquals(10, sum(PredatorCaps.caps(50))); }
}
