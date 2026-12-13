package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DayCounterTest {
    @Test void firstDay() { assertEquals(1, DayCounter.daysSurvived(0, 23999)); }
    @Test void dawnStartsDayTwo() { assertEquals(2, DayCounter.daysSurvived(0, 24000)); }
    @Test void startingLateInADayStillCountsTheNextDawn() { assertEquals(2, DayCounter.daysSurvived(23000, 24000)); }
    @Test void sameMoment() { assertEquals(1, DayCounter.daysSurvived(5000, 5000)); }
}
