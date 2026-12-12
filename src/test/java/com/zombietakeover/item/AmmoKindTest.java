package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AmmoKindTest {
    @Test
    void rifleTakesBullets() {
        assertEquals(AmmoKind.BULLETS, AmmoKind.of("zombietakeover:rifle"));
    }

    @Test
    void everyEnergyGunTakesCells() {
        for (String gun : new String[]{"laser_gun", "pulse_smg", "plasma_shotgun", "railgun", "flamethrower", "freeze_ray",
                "minigun", "rocket_launcher", "tesla_gun", "auto_shotgun"}) {
            assertEquals(AmmoKind.CELLS, AmmoKind.of("zombietakeover:" + gun), gun);
        }
    }

    @Test
    void bowsTakeArrows() {
        assertEquals(AmmoKind.ARROWS, AmmoKind.of("minecraft:bow"));
        assertEquals(AmmoKind.ARROWS, AmmoKind.of("minecraft:crossbow"));
    }

    @Test
    void anythingElseShowsNothing() {
        assertEquals(AmmoKind.NONE, AmmoKind.of("minecraft:stone_sword"));
        assertEquals(AmmoKind.NONE, AmmoKind.of("zombietakeover:frying_pan"));
        assertEquals(AmmoKind.NONE, AmmoKind.of("zombietakeover:energy_cell"));
    }
}
