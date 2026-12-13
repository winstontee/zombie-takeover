package com.capybarasurvival.rules;

import java.util.Locale;

/** The capybara's four predators. */
public enum PredatorKind {
    JAGUAR, PUMA, CAIMAN, ANACONDA;

    public String key() { return name().toLowerCase(Locale.ROOT); }

    /** Caimans and anacondas hunt from the water; jaguars and pumas from the land. */
    public boolean aquatic() { return this == CAIMAN || this == ANACONDA; }
}
