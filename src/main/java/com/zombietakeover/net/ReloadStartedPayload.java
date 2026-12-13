package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: your reload started and takes {@code ticks}; 0 means it was cancelled or finished. */
public record ReloadStartedPayload(int ticks) implements CustomPacketPayload {
    public static final Type<ReloadStartedPayload> TYPE = new Type<>(ZombieTakeover.id("reload_started"));
    public static final StreamCodec<FriendlyByteBuf, ReloadStartedPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> buf.writeVarInt(p.ticks), buf -> new ReloadStartedPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
