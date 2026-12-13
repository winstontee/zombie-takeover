package com.capybarasurvival.rules;

import java.util.EnumMap;

/** How many of each predator may hunt near one player, growing with the days they've survived. */
public final class PredatorCaps {
    public static final int MAX_TOTAL = 10;
    private static final PredatorKind[] RAMP = {PredatorKind.JAGUAR, PredatorKind.CAIMAN, PredatorKind.PUMA, PredatorKind.ANACONDA};

    private PredatorCaps() {}

    public static EnumMap<PredatorKind, Integer> caps(int day) {
        EnumMap<PredatorKind, Integer> m = new EnumMap<>(PredatorKind.class);
        m.put(PredatorKind.JAGUAR, 1);
        m.put(PredatorKind.PUMA, 1);
        m.put(PredatorKind.CAIMAN, 2);
        m.put(PredatorKind.ANACONDA, 1);
        int extras = Math.min(Math.max(0, (day - 1) / 2), MAX_TOTAL - 5);
        for (int i = 0; i < extras; i++) m.merge(RAMP[i % RAMP.length], 1, Integer::sum);
        return m;
    }
}
