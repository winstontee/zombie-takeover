package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: right mouse (aim down sights) went down or up while holding a gun. */
public record AimPayload(boolean aiming) implements CustomPacketPayload {
    public static final Type<AimPayload> TYPE = new Type<>(ZombieTakeover.id("aim"));
    public static final StreamCodec<FriendlyByteBuf, AimPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> buf.writeBoolean(p.aiming), buf -> new AimPayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
