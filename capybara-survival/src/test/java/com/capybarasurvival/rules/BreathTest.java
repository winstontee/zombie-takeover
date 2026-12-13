package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BreathTest {
    @Test void fiveMinutesUnderwater() { assertEquals(19, Breath.oxygenBonusFor(300)); }
    @Test void vanillaBreath() { assertEquals(0, Breath.oxygenBonusFor(15)); }
}
