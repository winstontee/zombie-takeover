package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecoilTest {
    @Test
    void kicksHardRightAfterTheShot() {
        assertTrue(Recoil.kick(0.5f) > 0.8f);
        assertEquals(1f, Recoil.kick(1f), 1e-6, "peak one tick after the shot");
    }

    @Test
    void settlesBackWithinSixTicks() {
        assertTrue(Recoil.kick(3f) < Recoil.kick(1.5f));
        assertEquals(0f, Recoil.kick(Recoil.SETTLE_TICKS), 1e-6);
        assertEquals(0f, Recoil.kick(40f), 1e-6);
    }

    @Test
    void noKickBeforeAShotOrWithNone() {
        assertEquals(0f, Recoil.kick(-1f), 1e-6);
        assertEquals(0f, Recoil.kick(Float.MAX_VALUE), 1e-6);
    }
}
