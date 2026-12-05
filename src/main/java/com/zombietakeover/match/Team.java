package com.zombietakeover.match;

public enum Team {
    NONE, ZOMBIE, HUMAN;

    public boolean isEnemyOf(Team other) {
        return (this == ZOMBIE && other == HUMAN) || (this == HUMAN && other == ZOMBIE);
    }
}
