package com.capybarasurvival.world;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Finding water near a spot: in square rings outward, a few blocks up and down. */
public final class WaterProximity {
    private WaterProximity() {}

    /** The closest water block within {@code radius} (checked every {@code step} blocks), or null. */
    public static @Nullable BlockPos nearestWater(Level level, BlockPos pos, int radius, int step) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int r = 0; r <= radius; r += step) {
            BlockPos best = null;
            int bestSq = Integer.MAX_VALUE;
            for (int dx = -r; dx <= r; dx += step) {
                for (int dz = -r; dz <= r; dz += step) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue; // ring only
                    int sq = dx * dx + dz * dz;
                    if (sq >= bestSq) continue;
                    for (int dy = -3; dy <= 1; dy++) {
                        m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                        if (level.isLoaded(m) && level.getFluidState(m).is(FluidTags.WATER)) {
                            best = m.immutable();
                            bestSq = sq;
                            break;
                        }
                    }
                }
            }
            if (best != null) return best; // the closest in the first ring with any water
        }
        return null;
    }

    /**
     * Horizontal distance to the nearest water within {@code maxRadius}, or {@code maxRadius + 1} if none. Every block
     * is checked out to 16; past that every second one (a 1-wide stream could be missed there, at most 1 block off).
     */
    public static double blocksFromWater(Level level, BlockPos pos, int maxRadius) {
        BlockPos w = nearestWater(level, pos, Math.min(maxRadius, 16), 1);
        if (w == null && maxRadius > 16) w = nearestWater(level, pos, maxRadius, 2);
        if (w == null) return maxRadius + 1;
        double dx = w.getX() - pos.getX(), dz = w.getZ() - pos.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
