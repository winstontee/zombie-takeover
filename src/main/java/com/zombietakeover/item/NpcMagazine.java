package com.zombietakeover.item;

/** A guard's or civilian's magazine: so many attacks, then a pause for the gun's reload time. Starts full. */
public final class NpcMagazine {
    public enum Result { FIRE, RELOADING, STARTED_RELOAD }

    private Gun gun;
    private int left;
    private int reloadUntil = -1;

    public Result attempt(Gun g, int tick) {
        GunStats s = GunStats.of(g);
        if (g != gun) {
            gun = g;
            left = s.npcAttacksPerMag();
            reloadUntil = -1;
        }
        if (reloadUntil >= 0) {
            if (tick < reloadUntil) return Result.RELOADING;
            reloadUntil = -1;
            left = s.npcAttacksPerMag();
        }
        if (left <= 0) {
            reloadUntil = tick + s.reloadTicks();
            return Result.STARTED_RELOAD;
        }
        return Result.FIRE;
    }

    public void spent() { left--; }
}
