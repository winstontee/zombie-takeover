package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Anyone can start a new match once the last one is over; operators can restart a running one. */
class NewMatchTest {
    @Test
    void anyoneOnceTheMatchIsOver() {
        assertTrue(NewMatch.allowed(true, true, false));
        assertFalse(NewMatch.allowed(true, false, false));
    }

    @Test
    void operatorsCanRestartARunningMatchButThereIsNothingToResetBeforeOneStarts() {
        assertTrue(NewMatch.allowed(true, false, true));
        assertFalse(NewMatch.allowed(false, false, true));
    }
}
