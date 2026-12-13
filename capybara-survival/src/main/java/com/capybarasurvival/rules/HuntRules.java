package com.capybarasurvival.rules;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/** How each predator chooses and reaches its prey. Distances are in blocks. */
public final class HuntRules {
    public static final double PUMA_MIN_WATER_DISTANCE = 12, PUMA_MAX_RANGE = 32;
    public static final double JAGUAR_DAY_RANGE = 6, JAGUAR_NIGHT_RANGE = 32;
    public static final double CAIMAN_WATER_STRIKE = 6, CAIMAN_BANK_STRIKE = 3, CAIMAN_BANK_WATER_DISTANCE = 3;
    public static final double SPOTTED_COSINE = 0.95;

    private HuntRules() {}

    /** The candidate with the fewest other capybaras within 8 blocks; ties go to the earliest in the list. */
    public static <T> Optional<T> mostIsolated(List<T> candidates, ToIntFunction<T> neighboursWithin8) {
        T best = null;
        int bestN = Integer.MAX_VALUE;
        for (T c : candidates) {
            int n = neighboursWithin8.applyAsInt(c);
            if (n < bestN) {
                best = c;
                bestN = n;
            }
        }
        return Optional.ofNullable(best);
    }

    /** How far away a puma notices a capybara: never within 12 blocks of water, sooner the further inland. */
    public static double pumaNoticeRange(double blocksFromWater) {
        return blocksFromWater <= PUMA_MIN_WATER_DISTANCE ? 0 : Math.min(PUMA_MAX_RANGE, blocksFromWater);
    }

    public static double jaguarRange(boolean daytime) { return daytime ? JAGUAR_DAY_RANGE : JAGUAR_NIGHT_RANGE; }

    public static boolean isDaytime(long dayTime) { return Math.floorMod(dayTime, 24000L) < 12000; }

    public static boolean caimanCanStrike(boolean targetInWater, double distance, double targetBlocksFromWater) {
        if (targetInWater) return distance <= CAIMAN_WATER_STRIKE;
        return targetBlocksFromWater <= CAIMAN_BANK_WATER_DISTANCE && distance <= CAIMAN_BANK_STRIKE;
    }

    /** Whether someone looking along {@code look} is looking straight at a thing in direction {@code toPredator}. */
    public static boolean isSpotted(double[] look, double[] toPredator) {
        double dot = 0, a = 0, b = 0;
        for (int i = 0; i < 3; i++) {
            dot += look[i] * toPredator[i];
            a += look[i] * look[i];
            b += toPredator[i] * toPredator[i];
        }
        if (a == 0 || b == 0) return false;
        return dot / Math.sqrt(a * b) >= SPOTTED_COSINE;
    }
}
