package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HuntRulesTest {
    @Test void picksTheMostIsolated() {
        List<Integer> neighbours = List.of(3, 0, 2);
        assertEquals(0, HuntRules.mostIsolated(neighbours, n -> n).orElseThrow());
    }

    @Test void tiesGoToTheFirst() {
        record C(String name, int n) {}
        List<C> cs = List.of(new C("a", 1), new C("b", 1));
        assertEquals("a", HuntRules.mostIsolated(cs, C::n).orElseThrow().name());
    }

    @Test void noCandidatesNoTarget() { assertTrue(HuntRules.mostIsolated(List.<Integer>of(), n -> n).isEmpty()); }

    @Test void pumaIgnoresCapybarasNearWater() {
        assertEquals(0, HuntRules.pumaNoticeRange(10));
        assertEquals(0, HuntRules.pumaNoticeRange(12));
    }

    @Test void pumaNoticesSoonerFurtherFromWater() {
        assertEquals(13, HuntRules.pumaNoticeRange(13));
        assertEquals(32, HuntRules.pumaNoticeRange(40));
    }

    @Test void jaguarRangeByTimeOfDay() {
        assertEquals(6, HuntRules.jaguarRange(true));
        assertEquals(32, HuntRules.jaguarRange(false));
    }

    @Test void daytimeIsTheFirstHalfOfEachDay() {
        assertTrue(HuntRules.isDaytime(0));
        assertTrue(HuntRules.isDaytime(11999));
        assertFalse(HuntRules.isDaytime(12000));
        assertFalse(HuntRules.isDaytime(23999));
        assertTrue(HuntRules.isDaytime(24000));
    }

    @Test void caimanStrikesInWaterWithinSix() {
        assertTrue(HuntRules.caimanCanStrike(true, 6, 0));
        assertFalse(HuntRules.caimanCanStrike(true, 7, 0));
    }

    @Test void caimanStrikesAtTheBankOnly() {
        assertTrue(HuntRules.caimanCanStrike(false, 3, 2));
        assertFalse(HuntRules.caimanCanStrike(false, 3, 5));
        assertFalse(HuntRules.caimanCanStrike(false, 4, 1));
    }

    @Test void spottedWhenLookingStraightAtIt() {
        assertTrue(HuntRules.isSpotted(new double[]{1, 0, 0}, new double[]{5, 0, 0}));
        assertFalse(HuntRules.isSpotted(new double[]{1, 0, 0}, new double[]{0, 0, 5}));
        assertFalse(HuntRules.isSpotted(new double[]{1, 0, 0}, new double[]{-5, 0, 0}));
    }
}
