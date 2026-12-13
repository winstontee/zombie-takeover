package com.zombietakeover.item;

/** Reload maths: how many shots go into the gun and how much ammo comes out of the bag. */
public final class Magazine {
    private Magazine() {}

    public record Fill(int shotsAdded, int ammoTaken) {}

    public static Fill fill(GunStats s, int inMag, int reserve) {
        int missing = Math.max(0, s.mag() - inMag);
        if (missing == 0 || reserve <= 0) return new Fill(0, 0);
        int taken = Math.min(reserve, ammoFor(s, missing));
        int added = Math.min(missing, taken * s.shotsPerAmmo() / s.ammoPerShot());
        return new Fill(added, ammoFor(s, added));
    }

    /** Shots the ammo in the bag is worth for this gun. */
    public static int reserveShots(GunStats s, int reserve) {
        return Math.max(0, reserve) * s.shotsPerAmmo() / s.ammoPerShot();
    }

    private static int ammoFor(GunStats s, int shots) {
        return (shots * s.ammoPerShot() + s.shotsPerAmmo() - 1) / s.shotsPerAmmo();
    }
}
