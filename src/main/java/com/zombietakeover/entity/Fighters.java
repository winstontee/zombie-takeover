package com.zombietakeover.entity;

import java.util.UUID;

/**
 * Which civilians are the fighting kind. Decided from the civilian's UUID, so it survives saves without extra data,
 * and raising the configured percentage only ever adds fighters.
 */
public final class Fighters {
    private Fighters() {}

    public static boolean isFighter(UUID id, int percent) {
        long h = id.getMostSignificantBits() * 0x9E3779B97F4A7C15L ^ id.getLeastSignificantBits();
        h ^= h >>> 33;
        return Math.floorMod(h, 100L) < percent;
    }
}
