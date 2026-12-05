package com.zombietakeover.net;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One leaderboard row as sent to clients. {@code team} is a {@link com.zombietakeover.match.Team} ordinal. */
public record BoardEntry(UUID id, String name, int team, int kills, int deaths) {
    static void writeList(FriendlyByteBuf buf, List<BoardEntry> list) {
        buf.writeVarInt(list.size());
        for (BoardEntry e : list) {
            buf.writeUUID(e.id);
            buf.writeUtf(e.name, 64);
            buf.writeVarInt(e.team);
            buf.writeVarInt(e.kills);
            buf.writeVarInt(e.deaths);
        }
    }

    static List<BoardEntry> readList(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 256);
        List<BoardEntry> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(new BoardEntry(buf.readUUID(), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        return out;
    }
}
