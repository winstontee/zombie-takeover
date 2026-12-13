package com.capybarasurvival.rules;

import java.util.Locale;

/** What ended a run. */
public enum DeathCause {
    JAGUAR, PUMA, CAIMAN, ANACONDA, DROWNING, STARVING, FALLING, OTHER;

    public static DeathCause of(PredatorKind kind) { return valueOf(kind.name()); }

    public String key() { return name().toLowerCase(Locale.ROOT); }
}
