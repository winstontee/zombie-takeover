package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the "New match (same world)" button on the end-of-match screen. */
public record NewMatchPayload() implements CustomPacketPayload {
    public static final Type<NewMatchPayload> TYPE = new Type<>(ZombieTakeover.id("new_match"));
    public static final StreamCodec<FriendlyByteBuf, NewMatchPayload> CODEC = StreamCodec.unit(new NewMatchPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
