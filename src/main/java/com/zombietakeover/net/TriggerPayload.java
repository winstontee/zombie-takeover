package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: left mouse (the trigger) went down or up while holding a gun. */
public record TriggerPayload(boolean down) implements CustomPacketPayload {
    public static final Type<TriggerPayload> TYPE = new Type<>(ZombieTakeover.id("trigger"));
    public static final StreamCodec<FriendlyByteBuf, TriggerPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> buf.writeBoolean(p.down), buf -> new TriggerPayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
