package com.capybarasurvival.rules;

/**
 * Vanilla players have 300 air and lose 1 per tick underwater, unless the oxygen-bonus attribute saves it:
 * each tick the air is kept with chance {@code bonus/(bonus+1)}. So {@code bonus = seconds*20/300 - 1} gives
 * that many seconds on average.
 */
public final class Breath {
    private Breath() {}

    public static int oxygenBonusFor(int seconds) { return seconds * 20 / 300 - 1; }
}
