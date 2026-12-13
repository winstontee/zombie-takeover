package com.capybarasurvival.net;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** What the server last told this client. No client-only imports, so the network handlers can live in common code. */
public final class ClientRunData {
    public static @Nullable RunSyncPayload latest;
    public static @Nullable RunEndPayload ended;
    /** Hooks the client installs at setup. */
    public static Runnable onWetlandsChanged = () -> {};
    public static Consumer<RunEndPayload> onRunEnd = p -> {};
    public static Consumer<AlarmPayload> onAlarm = p -> {};

    private ClientRunData() {}

    public static void clear() {
        latest = null;
        ended = null;
    }
}
