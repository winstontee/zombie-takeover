package com.zombietakeover.client;

import java.util.List;

/** Pure: the map's colours, and the key shown under it (supply sites in Level 1, where to go in Level 2). */
public final class MapKey {
    public static final int HOUSE = 0xFF8C7A5B;
    public static final int PLAZA = 0xFFB8B8B0;
    public static final int TOWER = 0xFF4E6A8C;
    public static final int MARKET = 0xFFF0962E;
    public static final int MARKET_FALLEN = 0xFF5C4630;
    public static final int DEPOT = 0xFF6FCF3A;
    public static final int DEPOT_FALLEN = 0xFF33402A;
    public static final int TURRET = 0xFF55FFFF;
    public static final int ZOMBIE = 0xFF3FD23F;
    public static final int GUARD = 0xFF2F7BFF;
    public static final int PERSON = 0xFFFFFFFF;
    public static final int YOU = 0xFFFFFF55;
    public static final int TARGET = 0xFFFF55FF;
    public static final int WAY = 0xFF55FFFF;

    public record Entry(String langKey, int color) {}

    private MapKey() {}

    public static List<Entry> entries(int level) {
        if (level == 2) {
            return List.of(new Entry("map.zombietakeover.target", TARGET), new Entry("map.zombietakeover.way", WAY),
                    new Entry("map.zombietakeover.you", YOU), new Entry("map.zombietakeover.zombie", ZOMBIE),
                    new Entry("map.zombietakeover.person", PERSON), new Entry("map.zombietakeover.guard", GUARD));
        }
        return List.of(new Entry("map.zombietakeover.depot", DEPOT), new Entry("map.zombietakeover.market", MARKET),
                new Entry("map.zombietakeover.tower", TOWER), new Entry("map.zombietakeover.house", HOUSE),
                new Entry("map.zombietakeover.turret", TURRET), new Entry("map.zombietakeover.you", YOU),
                new Entry("map.zombietakeover.zombie", ZOMBIE), new Entry("map.zombietakeover.person", PERSON),
                new Entry("map.zombietakeover.guard", GUARD));
    }
}
