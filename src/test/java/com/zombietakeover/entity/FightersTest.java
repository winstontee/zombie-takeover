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
}
