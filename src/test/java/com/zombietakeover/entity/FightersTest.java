package com.zombietakeover.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FightersTest {
    private static List<UUID> ids(int n) {
        Random r = new Random(42);
        List<UUID> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(new UUID(r.nextLong(), r.nextLong()));
        return out;
    }

    private static long count(List<UUID> ids, int percent) {
        return ids.stream().filter(id -> Fighters.isFighter(id, percent)).count();
    }

    @Test
    void zeroPercentMeansNobodyFights() {
        assertEquals(0, count(ids(1000), 0));
    }

    @Test
    void hundredPercentMeansEveryoneFights() {
        assertEquals(1000, count(ids(1000), 100));
    }

    @Test
    void halfFightAtFiftyPercent() {
        long n = count(ids(1000), 50);
        assertTrue(n >= 440 && n <= 560, "fighters at 50%: " + n);
    }

    @Test
    void raisingThePercentOnlyAddsFighters() {
        for (UUID id : ids(1000)) {
            if (Fighters.isFighter(id, 30)) assertTrue(Fighters.isFighter(id, 60), id.toString());
        }
    }

    @Test
    void saltedPicksAreIndependentOfFighters() {
        // A zombie's wrecker pick must not just repeat the fighter pick for the same UUID.
        int both = 0, picked = 0;
        for (UUID id : ids(2000)) {
            boolean p = Fighters.picked(id, 50, Fighters.WRECKER_SALT);
            if (p) picked++;
            if (p && Fighters.isFighter(id, 50)) both++;
        }
        assertTrue(picked >= 880 && picked <= 1120, "picked at 50%: " + picked);
        assertTrue(both >= 380 && both <= 620, "picked by both: " + both + " (independent would be about 500)");
    }
}
