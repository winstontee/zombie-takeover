package com.zombietakeover.item;

import org.jetbrains.annotations.Nullable;

/** Pure: every gun's shot effects: its sound, the colour of its muzzle flash, and how often effects may repeat. */
public enum Gun {
    RIFLE("rifle", 0xFFD27A, 1, true),
    LASER("laser_gun", 0xFF4030, 1, false),
    SMG("pulse_smg", 0x40E0FF, 1, false),
    PLASMA_SHOTGUN("plasma_shotgun", 0x7CFF3A, 1, false),
    RAILGUN("railgun", 0xB060FF, 1, false),
    FLAMETHROWER("flamethrower", 0xFF9A30, 4, true),
    FREEZE_RAY("freeze_ray", 0x9FE8FF, 1, false),
    MINIGUN("minigun", 0xFFD040, 1, true),
    ROCKET_LAUNCHER("rocket_launcher", 0xFFB040, 1, true),
    TESLA("tesla_gun", 0x96DCFF, 1, false),
    AUTO_SHOTGUN("auto_shotgun", 0xFFA040, 1, true);

    private final String itemId;
    private final int flashRgb;
    private final int minIntervalTicks;
    private final boolean firesFlame;

    Gun(String itemId, int flashRgb, int minIntervalTicks, boolean firesFlame) {
        this.itemId = itemId;
        this.flashRgb = flashRgb;
        this.minIntervalTicks = minIntervalTicks;
        this.firesFlame = firesFlame;
    }

    public String itemId() { return itemId; }

    public int flashRgb() { return flashRgb; }

    /** Effects for one shooter are shown at most this often (the flamethrower sprays every tick). */
    public int minIntervalTicks() { return minIntervalTicks; }

    /** Powder and fuel guns throw a flame out of the barrel; energy guns only flash in their colour. */
    public boolean firesFlame() { return firesFlame; }

    /** The sound event path, e.g. {@code gun.rifle}. */
    public String soundName() { return "gun." + itemId; }

    public static @Nullable Gun of(String id) {
        if (!id.startsWith("zombietakeover:")) return null;
        String path = id.substring("zombietakeover:".length());
        for (Gun g : values()) if (g.itemId.equals(path)) return g;
        return null;
    }
}
