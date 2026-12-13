package com.capybarasurvival.rules;

import java.util.HashMap;
import java.util.Map;

/** One capybara life, from spawn to death. */
public final class RunStats {
    public long startDayTime;
    public int grazed, alarms, closeEscapes;
    public double blocksSwum;
    /** Null while the run is alive. */
    public DeathCause cause;

    public RunStats(long startDayTime) { this.startDayTime = startDayTime; }

    public int days(long nowDayTime) { return DayCounter.daysSurvived(startDayTime, nowDayTime); }

    public Map<String, Number> toMap() {
        Map<String, Number> m = new HashMap<>();
        m.put("start", startDayTime);
        m.put("grazed", grazed);
        m.put("alarms", alarms);
        m.put("escapes", closeEscapes);
        m.put("swum", blocksSwum);
        m.put("cause", cause == null ? -1 : cause.ordinal());
        return m;
    }

    public static RunStats fromMap(Map<String, Number> m) {
        RunStats s = new RunStats(m.getOrDefault("start", 0L).longValue());
        s.grazed = m.getOrDefault("grazed", 0).intValue();
        s.alarms = m.getOrDefault("alarms", 0).intValue();
        s.closeEscapes = m.getOrDefault("escapes", 0).intValue();
        s.blocksSwum = m.getOrDefault("swum", 0.0).doubleValue();
        int c = m.getOrDefault("cause", -1).intValue();
        s.cause = c < 0 || c >= DeathCause.values().length ? null : DeathCause.values()[c];
        return s;
    }
}
