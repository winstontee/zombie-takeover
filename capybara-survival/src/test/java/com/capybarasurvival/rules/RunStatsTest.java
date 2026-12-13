package com.capybarasurvival.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunStatsTest {
    @Test void roundTripsThroughAMap() {
        RunStats s = new RunStats(48000);
        s.grazed = 12;
        s.blocksSwum = 340.5;
        s.alarms = 4;
        s.closeEscapes = 2;
        s.cause = DeathCause.CAIMAN;
        RunStats back = RunStats.fromMap(s.toMap());
        assertEquals(48000, back.startDayTime);
        assertEquals(12, back.grazed);
        assertEquals(340.5, back.blocksSwum, 1e-9);
        assertEquals(4, back.alarms);
        assertEquals(2, back.closeEscapes);
        assertEquals(DeathCause.CAIMAN, back.cause);
    }

    @Test void aLiveRunHasNoCause() { assertNull(RunStats.fromMap(new RunStats(0).toMap()).cause); }

    @Test void daysCountFromTheStart() { assertEquals(3, new RunStats(1000).days(49000)); }
}
