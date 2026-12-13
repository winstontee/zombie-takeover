package com.capybarasurvival.net;

import com.capybarasurvival.CapybaraSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → one client, every second: what that player's HUD shows, and whether they're in the Wetlands. */
public record RunSyncPayload(boolean wetlands, int day, int best, float grabProgress, boolean grabbed) implements CustomPacketPayload {
    public static final Type<RunSyncPayload> TYPE = new Type<>(CapybaraSurvival.id("run_sync"));
    public static final StreamCodec<ByteBuf, RunSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RunSyncPayload::wetlands,
            ByteBufCodecs.VAR_INT, RunSyncPayload::day,
            ByteBufCodecs.VAR_INT, RunSyncPayload::best,
            ByteBufCodecs.FLOAT, RunSyncPayload::grabProgress,
            ByteBufCodecs.BOOL, RunSyncPayload::grabbed,
            RunSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
