package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Players pick their Level 2 side; anyone who doesn't goes to the side that lost Level 1. */
class Level2PicksTest {
    @Test
    void unpickedPlayersJoinTheComeback() {
        assertEquals(Team.HUMAN, Level2Picks.sideFor(null, Team.HUMAN));
        assertEquals(Team.ZOMBIE, Level2Picks.sideFor(Team.NONE, Team.ZOMBIE));
    }

    @Test
    void aPickIsHonouredEvenForTheWinningSide() {
        assertEquals(Team.ZOMBIE, Level2Picks.sideFor(Team.ZOMBIE, Team.HUMAN));
        assertEquals(Team.HUMAN, Level2Picks.sideFor(Team.HUMAN, Team.ZOMBIE));
    }

    @Test
    void eachSideIsToldItsOwnGoal() {
        assertEquals("message.zombietakeover.level2", Level2Picks.briefing(Team.HUMAN, Team.HUMAN));
        assertEquals("message.zombietakeover.level2_defend_human", Level2Picks.briefing(Team.HUMAN, Team.ZOMBIE));
        assertEquals("message.zombietakeover.level2_zombies", Level2Picks.briefing(Team.ZOMBIE, Team.ZOMBIE));
        assertEquals("message.zombietakeover.level2_defend_zombie", Level2Picks.briefing(Team.ZOMBIE, Team.HUMAN));
    }
}
