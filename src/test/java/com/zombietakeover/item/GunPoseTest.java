package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GunPoseTest {
    @Test
    void gunsAreHeldTwoHanded() {
        assertTrue(GunPose.isGun("zombietakeover:rifle"));
        assertTrue(GunPose.isGun("zombietakeover:minigun"));
        assertTrue(GunPose.isGun("zombietakeover:auto_shotgun"));
    }

    @Test
    void bowsSwordsAndJunkKeepTheirOwnPose() {
        assertFalse(GunPose.isGun("minecraft:bow"), "vanilla already draws the bow");
        assertFalse(GunPose.isGun("minecraft:crossbow"));
        assertFalse(GunPose.isGun("minecraft:iron_sword"));
        assertFalse(GunPose.isGun("zombietakeover:frying_pan"));
    }
}
