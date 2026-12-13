package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GunTest {
    @Test
    void everyGunItemMapsToItsGun() {
        assertEquals(Gun.RIFLE, Gun.of("zombietakeover:rifle"));
        assertEquals(Gun.AUTO_SHOTGUN, Gun.of("zombietakeover:auto_shotgun"));
        assertEquals(Gun.MINIGUN, Gun.of("zombietakeover:minigun"));
        assertNull(Gun.of("minecraft:bow"));
        for (Gun g : Gun.values()) assertEquals(g, Gun.of("zombietakeover:" + g.itemId()), g.name());
    }

    @Test
    void powderGunsFlashFireButEnergyGunsDoNot() {
        assertTrue(Gun.RIFLE.firesFlame());
        assertTrue(Gun.MINIGUN.firesFlame());
        assertTrue(Gun.AUTO_SHOTGUN.firesFlame());
        assertTrue(Gun.FLAMETHROWER.firesFlame());
        assertFalse(Gun.LASER.firesFlame());
        assertFalse(Gun.FREEZE_RAY.firesFlame());
        assertFalse(Gun.TESLA.firesFlame());
    }

    @Test
    void reloadSoundOnDisk() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/assets/zombietakeover/sounds.json"));
        assertTrue(json.contains("\"gun.reload\""));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/zombietakeover/sounds/gun/reload.ogg")));
    }

    @Test
    void everyGunIsHeldAsAGun() {
        for (Gun g : Gun.values()) assertTrue(GunPose.isGun("zombietakeover:" + g.itemId()), g.name());
    }

    @Test
    void everyGunHasItsOwnSoundOnDisk() throws Exception {
        Set<String> seen = new HashSet<>();
        String json = Files.readString(Path.of("src/main/resources/assets/zombietakeover/sounds.json"));
        for (Gun g : Gun.values()) {
            assertTrue(seen.add(g.soundName()), "shared sound " + g.soundName());
            assertTrue(json.contains("\"" + g.soundName() + "\""), g.soundName() + " missing from sounds.json");
            assertTrue(Files.exists(Path.of("src/main/resources/assets/zombietakeover/sounds/" + g.soundName().replace('.', '/') + ".ogg")), g.soundName());
        }
    }

    @Test
    void continuousGunsDoNotSpamEffects() {
        assertTrue(Gun.FLAMETHROWER.minIntervalTicks() >= 4);
        assertEquals(1, Gun.RIFLE.minIntervalTicks());
    }
}
