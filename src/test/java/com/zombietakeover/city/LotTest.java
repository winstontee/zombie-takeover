package com.zombietakeover.city;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LotTest {
    private static Lot lot(Facing f) { return new Lot(0, LotType.HOUSE, 100, 200, 20, f); }

    @Test
    void toLocalUndoesToWorldForEveryFacing() {
        for (Facing f : Facing.values()) {
            Lot l = lot(f);
            for (int lx = 0; lx < 20; lx++) for (int lz = 0; lz < 20; lz++) {
                int[] w = l.toWorld(lx, lz);
                assertTrue(l.contains(w[0], w[1]), f + " " + lx + "," + lz + " lands outside the lot");
                assertArrayEquals(new int[]{lx, lz}, l.toLocal(w[0], w[1]), f.toString());
            }
        }
    }

    @Test
    void frontRowLooksOutTheFacingSide() {
        for (Facing f : Facing.values()) {
            Lot l = lot(f);
            int[] front = l.toWorld(9, 0), outside = l.toWorld(9, -1);
            assertEquals(front[0] + f.dx(), outside[0], f + " x");
            assertEquals(front[1] + f.dz(), outside[1], f + " z");
            assertTrue(!l.contains(outside[0], outside[1]), f + ": the cell in front of the door is outside the lot");
        }
    }

    @Test
    void northFacingIsTheOldLayout() {
        Lot l = lot(Facing.NORTH);
        assertArrayEquals(new int[]{103, 215}, l.toWorld(3, 15));
    }
}
