package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the side this player picked ({@link com.zombietakeover.match.Team} ordinal). */
public record ChooseTeamPayload(int team) implements CustomPacketPayload {
    public static final Type<ChooseTeamPayload> TYPE = new Type<>(ZombieTakeover.id("choose_team"));
    public static final StreamCodec<FriendlyByteBuf, ChooseTeamPayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> buf.writeVarInt(p.team), buf -> new ChooseTeamPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
