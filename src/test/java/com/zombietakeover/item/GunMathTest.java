package com.zombietakeover.item;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class GunMathTest {
    @Test
    void minigunSpinsUpThenFiresEveryOtherTick() {
        for (int t = 0; t < 20; t++) assertFalse(GunMath.minigunFires(t), "tick " + t);
        assertTrue(GunMath.minigunFires(20));
        assertFalse(GunMath.minigunFires(21));
        assertTrue(GunMath.minigunFires(22));
        assertEquals(4f, GunMath.MINIGUN_DAMAGE);
    }

    @Test
    void minigunUsesOneCellPerFourShots() {
        int used = 0;
        for (int shot = 0; shot < 8; shot++) if (GunMath.minigunUsesCell(shot)) used++;
        assertEquals(2, used);
        assertTrue(GunMath.minigunUsesCell(0), "the first shot needs a cell");
    }

    @Test
    void rocketDamageFallsOffToTheEdge() {
        assertEquals(16f, GunMath.rocketDamage(0), 1e-4);
        assertEquals(10f, GunMath.rocketDamage(2), 1e-4);
        assertEquals(4f, GunMath.rocketDamage(4), 1e-4);
        assertEquals(0f, GunMath.rocketDamage(4.01), 1e-4);
        assertEquals(3, GunMath.ROCKET_CELLS);
    }

    @Test
    void teslaChainsToFiveWithinHops() {
        double[][] line = {{0, 0, 0}, {5, 0, 0}, {10, 0, 0}, {15, 0, 0}, {20, 0, 0}, {25, 0, 0}, {30, 0, 0}};
        assertEquals(List.of(0, 1, 2, 3, 4), GunMath.teslaChain(line, 0));
        double[][] gap = {{0, 0, 0}, {5, 0, 0}, {13, 0, 0}};
        assertEquals(List.of(0, 1), GunMath.teslaChain(gap, 0));
        assertEquals(2, GunMath.TESLA_CELLS);
        assertEquals(10f, GunMath.TESLA_DAMAGE);
    }

    @Test
    void teslaJumpsToTheNearestNotTheFirstListed() {
        double[][] pts = {{0, 0, 0}, {5.5, 0, 0}, {2, 0, 0}};
        assertEquals(List.of(0, 2, 1), GunMath.teslaChain(pts, 0));
    }

    @Test
    void autoShotgunFiresEverySixTicks() {
        assertTrue(GunMath.autoShotgunFires(0));
        for (int t = 1; t < 6; t++) assertFalse(GunMath.autoShotgunFires(t));
        assertTrue(GunMath.autoShotgunFires(6));
        assertEquals(1, GunMath.AUTO_SHOTGUN_CELLS);
    }
}
