package com.zombietakeover.item;

import java.util.EnumMap;
import java.util.Map;

/**
 * How each gun fires and reloads. {@code mag} counts shots; a shot costs {@code ammoPerShot} ammo items, or one item
 * gives {@code shotsPerAmmo} shots (minigun, flamethrower). Times are in ticks; {@code windup} is the minigun's spin-up
 * or the railgun's charge. {@code zoom} is the field of view when aiming (0.5 for scoped guns).
 */
public record GunStats(FireMode mode, int mag, AmmoType ammo, int ammoPerShot, int shotsPerAmmo, int interval,
                       int reloadTicks, int windup, float zoom, boolean spreads, int npcShotsPerAttack) {
    public enum FireMode { SINGLE, AUTO, CHARGE }

    public enum AmmoType { BULLETS, CELLS }

    private static final Map<Gun, GunStats> ALL = new EnumMap<>(Gun.class);

    static {
        put(Gun.RIFLE, FireMode.SINGLE, 10, AmmoType.BULLETS, 1, 1, 12, 40, 0, 0.5f, true, 1);
        put(Gun.LASER, FireMode.SINGLE, 12, AmmoType.CELLS, 1, 1, 20, 40, 0, 0.75f, false, 1);
        put(Gun.SMG, FireMode.AUTO, 30, AmmoType.CELLS, 1, 1, 3, 40, 0, 0.75f, true, 3);
        put(Gun.PLASMA_SHOTGUN, FireMode.SINGLE, 6, AmmoType.CELLS, 2, 1, 25, 50, 0, 0.75f, false, 1);
        put(Gun.RAILGUN, FireMode.CHARGE, 4, AmmoType.CELLS, 4, 1, 30, 60, 20, 0.5f, false, 1);
        put(Gun.FLAMETHROWER, FireMode.AUTO, 50, AmmoType.CELLS, 1, 2, 2, 60, 0, 0.75f, false, 1);
        put(Gun.FREEZE_RAY, FireMode.SINGLE, 8, AmmoType.CELLS, 1, 1, 15, 40, 0, 0.75f, false, 1);
        put(Gun.MINIGUN, FireMode.AUTO, 100, AmmoType.CELLS, 1, 4, 2, 80, 20, 0.75f, true, 4);
        put(Gun.ROCKET_LAUNCHER, FireMode.SINGLE, 1, AmmoType.CELLS, 3, 1, 30, 50, 0, 0.75f, false, 1);
        put(Gun.TESLA, FireMode.SINGLE, 5, AmmoType.CELLS, 2, 1, 20, 50, 0, 0.75f, false, 1);
        put(Gun.AUTO_SHOTGUN, FireMode.AUTO, 12, AmmoType.CELLS, 1, 1, 6, 50, 0, 0.75f, false, 1);
    }

    private static void put(Gun g, FireMode mode, int mag, AmmoType ammo, int ammoPerShot, int shotsPerAmmo, int interval,
                            int reloadTicks, int windup, float zoom, boolean spreads, int npcShotsPerAttack) {
        ALL.put(g, new GunStats(mode, mag, ammo, ammoPerShot, shotsPerAmmo, interval, reloadTicks, windup, zoom, spreads, npcShotsPerAttack));
    }

    public static GunStats of(Gun gun) { return ALL.get(gun); }

    /** Attacks a guard or civilian gets from one magazine (an SMG attack is a burst of 3). */
    public int npcAttacksPerMag() { return Math.max(1, mag / npcShotsPerAttack); }
}
