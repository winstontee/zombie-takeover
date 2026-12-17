package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: show the pick-a-side screen; {@code level2} for the pick at the end of Level 1. */
public record OpenTeamChoicePayload(boolean level2) implements CustomPacketPayload {
    public static final Type<OpenTeamChoicePayload> TYPE = new Type<>(ZombieTakeover.id("open_team_choice"));
    public static final StreamCodec<FriendlyByteBuf, OpenTeamChoicePayload> CODEC = StreamCodec.ofMember(
            (p, buf) -> buf.writeBoolean(p.level2), buf -> new OpenTeamChoicePayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
