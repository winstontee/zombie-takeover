package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: show the "Zombie or Human?" screen. */
public record OpenTeamChoicePayload() implements CustomPacketPayload {
    public static final Type<OpenTeamChoicePayload> TYPE = new Type<>(ZombieTakeover.id("open_team_choice"));
    public static final StreamCodec<FriendlyByteBuf, OpenTeamChoicePayload> CODEC = StreamCodec.unit(new OpenTeamChoicePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
