package com.capybarasurvival.net;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.run.RunManager;
import com.capybarasurvival.world.Wetlands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Passes a herd's alarm bark to the capybara players who can hear it, counting at most one alarm per player per 5 s. */
public final class AlarmEvents {
    public static final double HEAR_RANGE = 32;
    private static final int COUNT_COOLDOWN = 100;
    private static final Map<UUID, Long> LAST_COUNTED = new ConcurrentHashMap<>();

    private AlarmEvents() {}

    public static void warnPlayers(ServerLevel level, WildCapybara barker, Predator predator) {
        long now = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            if (!Wetlands.isCapybara(p) || p.distanceToSqr(barker) > HEAR_RANGE * HEAR_RANGE) continue;
            PacketDistributor.sendToPlayer(p, new AlarmPayload(predator.kind().key(), predator.getX(), predator.getY(), predator.getZ()));
            if (now - LAST_COUNTED.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) >= COUNT_COOLDOWN) {
                LAST_COUNTED.put(p.getUUID(), now);
                RunManager m = RunManager.get(level);
                m.current(p.getUUID()).alarms++;
                m.markDirty();
            }
        }
    }
}
