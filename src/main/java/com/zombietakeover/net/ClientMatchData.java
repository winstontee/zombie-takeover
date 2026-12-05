package com.zombietakeover.net;

/** Latest match info on the client. Plain fields so the payload handler is safe to load on either side. */
public final class ClientMatchData {
    public static volatile MatchSyncPayload latest;

    private ClientMatchData() {}

    public static boolean active() {
        MatchSyncPayload p = latest;
        return p != null && p.active() && p.result() == 0;
    }

    public static void clear() { latest = null; }
}
