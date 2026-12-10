package com.zombietakeover.city;

/**
 * One square building plot, in world block coordinates. Building plans use lot-local cells {lx, lz} with the
 * door on the local front row (lz 0); {@code facing} says which world side that front looks out of, and
 * {@link #toWorld}/{@link #toLocal} convert. Local cells outside 0..size-1 map just outside the lot.
 */
public record Lot(int index, LotType type, int minX, int minZ, int size, Facing facing) {
    public int centerX() { return minX + size / 2; }
    public int centerZ() { return minZ + size / 2; }
    public int maxX() { return minX + size - 1; }
    public int maxZ() { return minZ + size - 1; }
    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX() && z >= minZ && z <= maxZ();
    }
    public boolean isSupplySite() { return type == LotType.MARKET || type == LotType.DEPOT; }

    /** World column {x, z} of a lot-local cell. */
    public int[] toWorld(int lx, int lz) {
        int e = size - 1;
        return switch (facing) {
            case NORTH -> new int[]{minX + lx, minZ + lz};
            case SOUTH -> new int[]{minX + e - lx, minZ + e - lz};
            case EAST -> new int[]{minX + e - lz, minZ + lx};
            case WEST -> new int[]{minX + lz, minZ + e - lx};
        };
    }

    /** Lot-local cell {lx, lz} of a world column. */
    public int[] toLocal(int x, int z) {
        int e = size - 1, ox = x - minX, oz = z - minZ;
        return switch (facing) {
            case NORTH -> new int[]{ox, oz};
            case SOUTH -> new int[]{e - ox, e - oz};
            case EAST -> new int[]{oz, e - ox};
            case WEST -> new int[]{e - oz, ox};
        };
    }
}
