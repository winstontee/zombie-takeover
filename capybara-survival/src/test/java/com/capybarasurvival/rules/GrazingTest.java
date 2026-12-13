package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GrazingTest {
    @Test void melonFeedsFour() { assertEquals(4, Grazing.bite("minecraft:melon").orElseThrow().food()); }

    @Test void grassBlockTurnsToDirt() {
        assertEquals("minecraft:dirt", Grazing.bite("minecraft:grass_block").orElseThrow().replaceWith());
    }

    @Test void sugarCaneLosesOnlyItsTop() {
        Grazing.Bite b = Grazing.bite("minecraft:sugar_cane").orElseThrow();
        assertEquals(2, b.food());
        assertEquals(Grazing.TOP, b.replaceWith());
    }

    @Test void seagrassLeavesWater() { assertEquals("minecraft:water", Grazing.bite("minecraft:seagrass").orElseThrow().replaceWith()); }

    @Test void stoneIsNotFood() { assertTrue(Grazing.bite("minecraft:stone").isEmpty()); }

    @Test void chewingTakesOneSecond() { assertEquals(20, Grazing.CHEW_TICKS); }
}
