package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the "Creative (build)" button on the pick-a-side screen. */
public record GoCreativePayload() implements CustomPacketPayload {
    public static final Type<GoCreativePayload> TYPE = new Type<>(ZombieTakeover.id("go_creative"));
    public static final StreamCodec<FriendlyByteBuf, GoCreativePayload> CODEC = StreamCodec.unit(new GoCreativePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
