package com.zombietakeover.match;

import org.jetbrains.annotations.Nullable;

/** Which side a player starts Level 2 on: their pick, or the side that lost Level 1 if they didn't pick. */
public final class Level2Picks {
    private Level2Picks() {}

    public static Team sideFor(@Nullable Team picked, Team comeback) {
        return picked == null || picked == Team.NONE ? comeback : picked;
    }
}
