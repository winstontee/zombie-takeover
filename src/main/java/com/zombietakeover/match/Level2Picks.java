package com.zombietakeover.match;

import org.jetbrains.annotations.Nullable;

/** Which side a player starts Level 2 on: their pick, or the side that lost Level 1 if they didn't pick. */
public final class Level2Picks {
    private Level2Picks() {}

    public static Team sideFor(@Nullable Team picked, Team comeback) {
        return picked == null || picked == Team.NONE ? comeback : picked;
    }

    /** The lang key of what a player on {@code side} has to do in Level 2, when {@code comeback} makes the comeback. */
    public static String briefing(Team side, Team comeback) {
        if (side == Team.HUMAN) return comeback == Team.HUMAN ? "message.zombietakeover.level2" : "message.zombietakeover.level2_defend_human";
        return comeback == Team.ZOMBIE ? "message.zombietakeover.level2_zombies" : "message.zombietakeover.level2_defend_zombie";
    }
}
