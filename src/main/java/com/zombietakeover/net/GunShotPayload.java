package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: someone just fired {@code gun} (a {@link com.zombietakeover.item.Gun} ordinal). Drives recoil and the muzzle flash. */
public record GunShotPayload(int entityId, int gun) implements CustomPacketPayload {
    public static final Type<GunShotPayload> TYPE = new Type<>(ZombieTakeover.id("gun_shot"));
    public static final StreamCodec<FriendlyByteBuf, GunShotPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> { buf.writeVarInt(p.entityId); buf.writeVarInt(p.gun); },
            buf -> new GunShotPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
