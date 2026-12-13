package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static com.zombietakeover.item.Trigger.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class TriggerTest {
    private static final GunStats RIFLE = GunStats.of(Gun.RIFLE);

    @Test
    void singleFiresOncePerClick() {
        Trigger t = new Trigger();
        assertEquals(FIRE, t.step(RIFLE, true, 0));
        for (int i = 1; i <= 30; i++) assertEquals(NONE, t.step(RIFLE, true, i), "held " + i);
        assertEquals(NONE, t.step(RIFLE, false, 31));
        assertEquals(FIRE, t.step(RIFLE, true, 32));
    }

    @Test
    void singleRespectsInterval() {
        Trigger t = new Trigger();
        assertEquals(FIRE, t.step(RIFLE, true, 0));
        t.step(RIFLE, false, 1);
        assertEquals(NONE, t.step(RIFLE, true, 5));
        t.step(RIFLE, false, 6);
        assertEquals(FIRE, t.step(RIFLE, true, 12));
    }

    @Test
    void autoFiresEveryIntervalWhileHeld() {
        GunStats smg = GunStats.of(Gun.SMG);
        Trigger t = new Trigger();
        StringBuilder fired = new StringBuilder();
        for (int i = 0; i <= 9; i++) if (t.step(smg, true, i) == FIRE) fired.append(i).append(',');
        assertEquals("0,3,6,9,", fired.toString());
    }

    @Test
    void minigunSpinsUpFirst() {
        GunStats mini = GunStats.of(Gun.MINIGUN);
        Trigger t = new Trigger();
        StringBuilder fired = new StringBuilder();
        for (int i = 0; i <= 23; i++) if (t.step(mini, true, i) == FIRE) fired.append(i).append(',');
        assertEquals("20,22,", fired.toString());
    }

    @Test
    void chargeFiresOnReleaseOnlyWhenCharged() {
        GunStats rail = GunStats.of(Gun.RAILGUN);
        Trigger t = new Trigger();
        for (int i = 0; i <= 10; i++) assertEquals(NONE, t.step(rail, true, i));
        assertEquals(NONE, t.step(rail, false, 11));
        Trigger.Action charged = NONE;
        for (int i = 40; i <= 60; i++) {
            Trigger.Action a = t.step(rail, true, i);
            assertNotEquals(FIRE, a);
            if (i == 60) charged = a;
        }
        assertEquals(CHARGED, charged);
        assertEquals(FIRE, t.step(rail, false, 61));
    }

    @Test
    void resetDropsTheCharge() {
        GunStats rail = GunStats.of(Gun.RAILGUN);
        Trigger t = new Trigger();
        for (int i = 0; i < 25; i++) t.step(rail, true, i);
        t.reset();
        assertEquals(NONE, t.step(rail, false, 25));
    }
}
