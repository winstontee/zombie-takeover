package com.zombietakeover.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AmmoHudTest {
    @Test
    void emptyMagazineIsRed() {
        assertEquals(AmmoHud.RED, AmmoHud.color(0, 10));
    }

    @Test
    void lastQuarterIsYellow() {
        assertEquals(AmmoHud.YELLOW, AmmoHud.color(2, 10));
        assertEquals(AmmoHud.YELLOW, AmmoHud.color(1, 1 * 4));
        assertEquals(AmmoHud.WHITE, AmmoHud.color(3, 10));
    }

    @Test
    void singleShotGunIsWhiteWhenLoaded() {
        assertEquals(AmmoHud.WHITE, AmmoHud.color(1, 1));
    }

    @Test
    void magazineTextShowsLoadedOverSize() {
        assertEquals("7 / 10", AmmoHud.magText(7, 10));
    }
}
