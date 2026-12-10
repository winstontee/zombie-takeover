package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Server → client when the match ends: everything on the stats screen. {@code turretDestroyedAtTicks} is the match
 * time the antidote turret fell, or -1 if it is still standing. {@code level} is the level the game ended on.
 */
public record MatchEndPayload(int result, int ticksPlayed, int zombies, int humans, int infections, int zombiesDestroyed,
                              int depotsFallen, int depotsTotal, int marketsFallen, int marketsTotal,
                              int cures, int turretDestroyedAtTicks, int level,
                              List<BoardEntry> board) implements CustomPacketPayload {
    public static final Type<MatchEndPayload> TYPE = new Type<>(ZombieTakeover.id("match_end"));
    public static final StreamCodec<FriendlyByteBuf, MatchEndPayload> CODEC = StreamCodec.ofMember(MatchEndPayload::write, MatchEndPayload::read);

    private void write(FriendlyByteBuf buf) {
        for (int v : new int[]{result, ticksPlayed, zombies, humans, infections, zombiesDestroyed, depotsFallen, depotsTotal, marketsFallen, marketsTotal, cures, turretDestroyedAtTicks, level}) {
            buf.writeVarInt(v);
        }
        BoardEntry.writeList(buf, board);
    }

    private static MatchEndPayload read(FriendlyByteBuf buf) {
        int[] v = new int[13];
        for (int i = 0; i < v.length; i++) v[i] = buf.readVarInt();
        return new MatchEndPayload(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], BoardEntry.readList(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
