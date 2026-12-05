package com.zombietakeover.entity.ai;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Where a zombie with nobody in sight drifts to: the middle of the nearest group of zombies. */
public final class Herding {
    public static final double RANGE = 48;
    public static final double GROUP = 16;
    public static final double CLOSE_ENOUGH = 8;

    private Herding() {}

    /**
     * @param self    this zombie's {x, z}
     * @param zombies other zombies' {x, z}
     * @return the {x, z} to walk to, or null to just wander (already with a herd, or none in range)
     */
    public static @Nullable double[] destination(double[] self, List<double[]> zombies) {
        double[] nearest = null;
        double nearestD = RANGE;
        for (double[] z : zombies) {
            double d = Math.hypot(z[0] - self[0], z[1] - self[1]);
            if (d <= nearestD) { nearestD = d; nearest = z; }
        }
        if (nearest == null || nearestD <= CLOSE_ENOUGH) return null;
        double sx = 0, sz = 0;
        int n = 0;
        for (double[] z : zombies) {
            if (Math.hypot(z[0] - nearest[0], z[1] - nearest[1]) <= GROUP) { sx += z[0]; sz += z[1]; n++; }
        }
        return new double[]{sx / n, sz / n};
    }
}
