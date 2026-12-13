package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static com.zombietakeover.item.GunStats.AmmoType.*;
import static com.zombietakeover.item.GunStats.FireMode.*;
import static org.junit.jupiter.api.Assertions.*;

class GunStatsTest {
    @Test
    void matchesTheSpecTable() {
        GunStats rifle = GunStats.of(Gun.RIFLE);
        assertEquals(SINGLE, rifle.mode());
        assertEquals(10, rifle.mag());
        assertEquals(BULLETS, rifle.ammo());
        assertEquals(12, rifle.interval());
        assertEquals(40, rifle.reloadTicks());
        assertEquals(0.5f, rifle.zoom());
        GunStats mini = GunStats.of(Gun.MINIGUN);
        assertEquals(100, mini.mag());
        assertEquals(4, mini.shotsPerAmmo());
        assertEquals(20, mini.windup());
        assertEquals(80, mini.reloadTicks());
        assertEquals(AUTO, mini.mode());
        assertEquals(50, GunStats.of(Gun.FLAMETHROWER).mag());
        assertEquals(2, GunStats.of(Gun.FLAMETHROWER).shotsPerAmmo());
        GunStats rail = GunStats.of(Gun.RAILGUN);
        assertEquals(CHARGE, rail.mode());
        assertEquals(20, rail.windup());
        assertEquals(4, rail.ammoPerShot());
        for (Gun g : Gun.values()) {
            GunStats s = GunStats.of(g);
            assertNotNull(s, g.name());
            assertTrue(s.mag() >= 1, g.name());
            assertTrue(s.reloadTicks() >= 20, g.name());
            assertEquals(g == Gun.RIFLE ? BULLETS : CELLS, s.ammo(), g.name());
        }
    }

    @Test
    void npcAttacksPerMag() {
        assertEquals(10, GunStats.of(Gun.SMG).npcAttacksPerMag());
        assertEquals(25, GunStats.of(Gun.MINIGUN).npcAttacksPerMag());
        assertEquals(10, GunStats.of(Gun.RIFLE).npcAttacksPerMag());
        assertEquals(1, GunStats.of(Gun.ROCKET_LAUNCHER).npcAttacksPerMag());
    }
}
