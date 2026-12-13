package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MagazineTest {
    private static final GunStats RIFLE = GunStats.of(Gun.RIFLE);
    private static final GunStats PLASMA = GunStats.of(Gun.PLASMA_SHOTGUN);
    private static final GunStats MINIGUN = GunStats.of(Gun.MINIGUN);

    @Test
    void topsUpFromAFullBag() {
        assertEquals(new Magazine.Fill(7, 7), Magazine.fill(RIFLE, 3, 64));
    }

    @Test
    void takesWhatIsLeftWhenShort() {
        assertEquals(new Magazine.Fill(2, 2), Magazine.fill(RIFLE, 3, 2));
    }

    @Test
    void fullMagazineTakesNothing() {
        assertEquals(new Magazine.Fill(0, 0), Magazine.fill(RIFLE, 10, 64));
    }

    @Test
    void neverTakesAnOddCellItCannotUse() {
        assertEquals(new Magazine.Fill(2, 4), Magazine.fill(PLASMA, 0, 5));
    }

    @Test
    void severalShotsPerCellRoundUpButNeverOverfill() {
        assertEquals(new Magazine.Fill(3, 1), Magazine.fill(MINIGUN, 97, 50));
        assertEquals(new Magazine.Fill(40, 10), Magazine.fill(MINIGUN, 0, 10));
        assertEquals(new Magazine.Fill(0, 0), Magazine.fill(MINIGUN, 0, 0));
    }

    @Test
    void spareShotsInTheBag() {
        assertEquals(40, Magazine.reserveShots(MINIGUN, 10));
        assertEquals(2, Magazine.reserveShots(PLASMA, 5));
        assertEquals(0, Magazine.reserveShots(RIFLE, 0));
    }
}
