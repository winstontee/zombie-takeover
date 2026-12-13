package com.capybarasurvival.rules;

/** Days survived: day 1 at the start, one more for every dawn (each multiple of 24000 day-time) since. */
public final class DayCounter {
    private DayCounter() {}

    public static int daysSurvived(long startDayTime, long nowDayTime) {
        return (int) (Math.floorDiv(nowDayTime, 24000L) - Math.floorDiv(startDayTime, 24000L)) + 1;
    }
}
