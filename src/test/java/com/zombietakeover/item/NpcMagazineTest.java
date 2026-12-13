package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static com.zombietakeover.item.NpcMagazine.Result.*;
import static org.junit.jupiter.api.Assertions.*;

class NpcMagazineTest {
    @Test
    void firesAFullMagazineThenReloadsForTheGunsTime() {
        NpcMagazine m = new NpcMagazine();
        int t = 100;
        for (int i = 0; i < 10; i++) {
            assertEquals(FIRE, m.attempt(Gun.RIFLE, t));
            m.spent();
            t += 30;
        }
        assertEquals(STARTED_RELOAD, m.attempt(Gun.RIFLE, t));
        assertEquals(RELOADING, m.attempt(Gun.RIFLE, t + 39));
        assertEquals(FIRE, m.attempt(Gun.RIFLE, t + 40));
    }

    @Test
    void newGunStartsFull() {
        NpcMagazine m = new NpcMagazine();
        assertEquals(FIRE, m.attempt(Gun.ROCKET_LAUNCHER, 0));
        m.spent();
        assertEquals(STARTED_RELOAD, m.attempt(Gun.ROCKET_LAUNCHER, 30));
        assertEquals(FIRE, m.attempt(Gun.LASER, 31));
    }
}
