package com.zombietakeover.item;

import java.util.Set;

/** Pure: what a held weapon fires, by item id, for the ammo count beside the hotbar. */
public enum AmmoKind {
    NONE, BULLETS, CELLS, ARROWS;

    private static final Set<String> CELL_GUNS = Set.of("laser_gun", "pulse_smg", "plasma_shotgun", "railgun", "flamethrower",
            "freeze_ray", "minigun", "rocket_launcher", "tesla_gun", "auto_shotgun");

    public static AmmoKind of(String itemId) {
        if (itemId.equals("zombietakeover:rifle")) return BULLETS;
        if (itemId.equals("minecraft:bow") || itemId.equals("minecraft:crossbow")) return ARROWS;
        if (itemId.startsWith("zombietakeover:") && CELL_GUNS.contains(itemId.substring("zombietakeover:".length()))) return CELLS;
        return NONE;
    }
}
