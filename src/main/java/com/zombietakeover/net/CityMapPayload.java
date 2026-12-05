package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client on join: enough to rebuild the city layout for the minimap. */
public record CityMapPayload(long seed, int markets, int depots) implements CustomPacketPayload {
    public static final Type<CityMapPayload> TYPE = new Type<>(ZombieTakeover.id("city_map"));
    public static final StreamCodec<FriendlyByteBuf, CityMapPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> { buf.writeLong(p.seed); buf.writeVarInt(p.markets); buf.writeVarInt(p.depots); },
            buf -> new CityMapPayload(buf.readLong(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
