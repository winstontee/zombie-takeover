package com.zombietakeover.entity;

import java.util.UUID;

/**
 * Which civilians are the fighting kind. Decided from the civilian's UUID, so it survives saves without extra data,
 * and raising the configured percentage only ever adds fighters.
 */
public final class Fighters {
    private Fighters() {}

    /** Salt for picking which zombies are wreckers, independent of the fighter pick. */
    public static final long WRECKER_SALT = 0x5DEECE66DL;

    public static boolean isFighter(UUID id, int percent) { return picked(id, percent, 0L); }

    /** Picks {@code percent} of all UUIDs; a different {@code salt} gives an independent pick. */
    public static boolean picked(UUID id, int percent, long salt) {
        long h = (id.getMostSignificantBits() ^ salt) * 0x9E3779B97F4A7C15L ^ id.getLeastSignificantBits();
        h ^= h >>> 33;
        return Math.floorMod(h, 100L) < percent;
    }
}
