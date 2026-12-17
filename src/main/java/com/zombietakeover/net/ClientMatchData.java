package com.zombietakeover.net;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.match.Team;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Latest match info on the client. Plain Java so payload handlers are safe to register on a dedicated
 * server; the client package plugs in the screen-opening hooks at startup.
 */
public final class ClientMatchData {
    public static volatile MatchSyncPayload latest;
    public static volatile CityLayout layout;
    public static volatile MatchEndPayload ended;

    public static java.util.function.Consumer<Boolean> onTeamChoice = level2 -> {};
    public static Consumer<MatchEndPayload> onMatchEnd = p -> {};
    public static Consumer<GunShotPayload> onGunShot = p -> {};
    public static Consumer<ReloadStartedPayload> onReload = p -> {};

    private ClientMatchData() {}

    public static boolean active() {
        MatchSyncPayload p = latest;
        return p != null && p.active() && p.result() == 0;
    }

    public static Team myTeam() {
        MatchSyncPayload p = latest;
        return p == null ? Team.NONE : Team.values()[Math.floorMod(p.myTeam(), Team.values().length)];
    }

    public static Team teamOf(UUID id) {
        MatchSyncPayload p = latest;
        if (p == null) return Team.NONE;
        for (BoardEntry e : p.board()) if (e.id().equals(id)) return Team.values()[Math.floorMod(e.team(), Team.values().length)];
        return Team.NONE;
    }

    public static com.zombietakeover.match.Momentum.Phase turretPhase() {
        MatchSyncPayload p = latest;
        var phases = com.zombietakeover.match.Momentum.Phase.values();
        return p == null ? phases[0] : phases[Math.floorMod(p.turretPhase(), phases.length)];
    }

    public static void clear() {
        latest = null;
        layout = null;
        ended = null;
    }
}
