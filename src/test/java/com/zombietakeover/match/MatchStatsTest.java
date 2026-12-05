package com.zombietakeover.match;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MatchStatsTest {
    private final UUID ann = UUID.randomUUID(), bob = UUID.randomUUID(), cat = UUID.randomUUID();

    private MatchStats three() {
        MatchStats s = new MatchStats();
        s.join(ann, "Ann");
        s.join(bob, "Bob");
        s.join(cat, "Cat");
        s.setTeam(ann, Team.ZOMBIE);
        s.setTeam(bob, Team.HUMAN);
        s.setTeam(cat, Team.HUMAN);
        return s;
    }

    @Test
    void newPlayersHaveNoTeam() {
        MatchStats s = new MatchStats();
        s.join(ann, "Ann");
        assertEquals(Team.NONE, s.team(ann));
        assertEquals(Team.NONE, s.team(UUID.randomUUID()), "unknown player");
    }

    @Test
    void leaderboardSortsByKillsThenFewestDeathsThenName() {
        MatchStats s = three();
        s.addKill(bob); s.addKill(bob);
        s.addKill(ann); s.addKill(ann); s.addDeath(ann);
        s.addKill(cat);
        List<MatchStats.Entry> board = s.leaderboard();
        assertEquals(List.of("Bob", "Ann", "Cat"), board.stream().map(MatchStats.Entry::name).toList());
        assertEquals(2, board.get(1).kills());
        assertEquals(1, board.get(1).deaths());
    }

    @Test
    void playersWhoHaveNotPickedAreLeftOff() {
        MatchStats s = three();
        UUID dan = UUID.randomUUID();
        s.join(dan, "Dan");
        assertEquals(3, s.leaderboard().size());
    }

    @Test
    void infectingAHumanPlayerMovesThemToZombies() {
        MatchStats s = three();
        assertTrue(s.infect(bob));
        assertEquals(Team.ZOMBIE, s.team(bob));
        assertFalse(s.infect(bob), "already a zombie");
        assertFalse(s.infect(UUID.randomUUID()), "unknown player");
    }

    @Test
    void rejoiningKeepsTeamAndScoreButUpdatesName() {
        MatchStats s = three();
        s.addKill(ann);
        s.join(ann, "Annie");
        assertEquals(Team.ZOMBIE, s.team(ann));
        assertEquals("Annie", s.leaderboard().stream().filter(e -> e.id().equals(ann)).findFirst().orElseThrow().name());
        assertEquals(1, s.leaderboard().stream().filter(e -> e.id().equals(ann)).findFirst().orElseThrow().kills());
    }

    @Test
    void totalsCountInfectionsAndZombiesDestroyed() {
        MatchStats s = three();
        s.countInfection(); s.countInfection();
        s.countZombieDestroyed();
        assertEquals(2, s.infections());
        assertEquals(1, s.zombiesDestroyed());
    }

    @Test
    void enemiesAreOnOppositeTeams() {
        assertTrue(Team.ZOMBIE.isEnemyOf(Team.HUMAN));
        assertTrue(Team.HUMAN.isEnemyOf(Team.ZOMBIE));
        assertFalse(Team.HUMAN.isEnemyOf(Team.HUMAN));
        assertFalse(Team.NONE.isEnemyOf(Team.ZOMBIE));
    }

    @Test
    void cureSwitchesZombieToHuman() {
        MatchStats s = three();
        assertTrue(s.cure(ann));
        assertEquals(Team.HUMAN, s.team(ann));
        assertFalse(s.cure(UUID.randomUUID()), "unknown player");
    }

    @Test
    void cureIgnoresHumans() {
        MatchStats s = three();
        assertFalse(s.cure(bob));
        assertEquals(Team.HUMAN, s.team(bob));
        MatchStats none = new MatchStats();
        none.join(ann, "Ann");
        assertFalse(none.cure(ann), "a player who never picked a side");
        assertEquals(Team.NONE, none.team(ann));
    }

    @Test
    void curesCountAndRestore() {
        MatchStats s = three();
        s.countCure(); s.countCure();
        s.countInfection();
        assertEquals(2, s.cures());
        MatchStats copy = new MatchStats();
        copy.restore(s.all(), s.infections(), s.zombiesDestroyed(), s.cures());
        assertEquals(2, copy.cures());
        assertEquals(1, copy.infections());
        assertEquals(Team.ZOMBIE, copy.team(ann));
    }
}
