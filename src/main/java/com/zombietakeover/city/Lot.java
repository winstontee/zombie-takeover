package com.zombietakeover.city;

/** One square building plot of the city grid, in world block coordinates. */
public record Lot(int index, LotType type, int minX, int minZ, int size) {
    public int centerX() { return minX + size / 2; }
    public int centerZ() { return minZ + size / 2; }
    public int maxX() { return minX + size - 1; }
    public int maxZ() { return minZ + size - 1; }
    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX() && z >= minZ && z <= maxZ();
    }
    public boolean isSupplySite() { return type == LotType.MARKET || type == LotType.DEPOT; }
}
