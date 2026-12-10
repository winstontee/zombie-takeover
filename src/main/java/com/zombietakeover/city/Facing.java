package com.zombietakeover.city;

/** Which way a building's front (door) side looks out, in world terms: NORTH is toward -Z. */
public enum Facing {
    NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);

    private final int dx, dz;

    Facing(int dx, int dz) { this.dx = dx; this.dz = dz; }

    public int dx() { return dx; }

    public int dz() { return dz; }
}
