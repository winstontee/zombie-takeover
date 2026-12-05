package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: everything the HUD shows. */
public record MatchSyncPayload(boolean active, int ticksLeft, int zombies, int humans,
                               int depotsLeft, int depotsTotal, int marketsLeft, int marketsTotal, int result)
        implements CustomPacketPayload {
    public static final Type<MatchSyncPayload> TYPE = new Type<>(ZombieTakeover.id("match_sync"));
    public static final StreamCodec<FriendlyByteBuf, MatchSyncPayload> CODEC = StreamCodec.ofMember(MatchSyncPayload::write, MatchSyncPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeVarInt(ticksLeft);
        buf.writeVarInt(zombies);
        buf.writeVarInt(humans);
        buf.writeVarInt(depotsLeft);
        buf.writeVarInt(depotsTotal);
        buf.writeVarInt(marketsLeft);
        buf.writeVarInt(marketsTotal);
        buf.writeVarInt(result);
    }

    private static MatchSyncPayload read(FriendlyByteBuf buf) {
        return new MatchSyncPayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
