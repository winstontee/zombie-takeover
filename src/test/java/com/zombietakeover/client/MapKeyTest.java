package com.zombietakeover.client;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MapKeyTest {
    private static List<String> names(int level) {
        return MapKey.entries(level).stream().map(MapKey.Entry::langKey).toList();
    }

    @Test
    void level1ExplainsTheSupplySites() {
        List<String> k = names(1);
        assertTrue(k.contains("map.zombietakeover.depot"));
        assertTrue(k.contains("map.zombietakeover.market"));
        assertTrue(k.contains("map.zombietakeover.tower"));
        assertTrue(k.contains("map.zombietakeover.house"));
        assertTrue(k.contains("map.zombietakeover.turret"));
        assertFalse(k.contains("map.zombietakeover.target"));
    }

    @Test
    void level2ExplainsWhereToGo() {
        List<String> k = names(2);
        assertTrue(k.contains("map.zombietakeover.target"));
        assertTrue(k.contains("map.zombietakeover.way"));
        assertFalse(k.contains("map.zombietakeover.depot"), "supply sites don't matter underground");
        assertFalse(k.contains("map.zombietakeover.turret"), "the antidote gun is gone in Level 2");
    }

    @Test
    void bothLevelsShowYouAndTheTwoSides() {
        for (int level : new int[]{1, 2}) {
            List<String> k = names(level);
            assertTrue(k.containsAll(List.of("map.zombietakeover.you", "map.zombietakeover.zombie", "map.zombietakeover.person", "map.zombietakeover.guard")), "level " + level);
        }
    }

    @Test
    void everyColourIsOpaqueAndDistinct() {
        for (int level : new int[]{1, 2}) {
            List<MapKey.Entry> e = MapKey.entries(level);
            assertEquals(e.size(), e.stream().map(MapKey.Entry::color).distinct().count(), "level " + level);
            for (MapKey.Entry x : e) assertEquals(0xFF, x.color() >>> 24, x.langKey());
        }
    }
}
