package com.zombietakeover.item;

/** Pure: which held items are guns, held two-handed at the shoulder (bows and crossbows keep vanilla's pose). */
public final class GunPose {
    private GunPose() {}

    public static boolean isGun(String itemId) {
        AmmoKind k = AmmoKind.of(itemId);
        return k == AmmoKind.BULLETS || k == AmmoKind.CELLS;
    }
}
