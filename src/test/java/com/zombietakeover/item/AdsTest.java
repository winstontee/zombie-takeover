package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdsTest {
    @Test
    void raisesInFourTicksAndLowersAgain() {
        float p = 0f;
        float[] up = {0.25f, 0.5f, 0.75f, 1f, 1f};
        for (float want : up) assertEquals(want, p = Ads.progress(p, true), 1e-6);
        float[] down = {0.75f, 0.5f, 0.25f, 0f, 0f};
        for (float want : down) assertEquals(want, p = Ads.progress(p, false), 1e-6);
    }

    @Test
    void zoomFollowsProgress() {
        assertEquals(0.5f, Ads.fov(0.5f, 1f), 1e-6);
        assertEquals(1f, Ads.fov(0.5f, 0f), 1e-6);
        float mid = Ads.fov(0.5f, 0.5f);
        assertTrue(mid > 0.5f && mid < 1f);
    }

    @Test
    void aimingTightensSpread() {
        assertEquals(0.4f, Ads.spread(1f, true), 1e-6);
        assertEquals(1f, Ads.spread(1f, false), 1e-6);
    }
}
