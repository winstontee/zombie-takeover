package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Server → one client, every second: what that player's HUD, map and leaderboard show. {@code turretPhase} is a
 * {@link com.zombietakeover.match.Momentum.Phase} ordinal. {@code level} is 1 or 2; {@code changeoverTicks} counts down the
 * "city has fallen" pause before Level 2's clock starts; {@code goal*} and {@code down*} are where Level 2 points this player
 * (a {@link com.zombietakeover.match.Level2Guide} kind; NONE in Level 1).
 */
public record MatchSyncPayload(boolean active, int ticksLeft, int zombies, int humans,
                               int depotsLeft, int depotsTotal, int marketsLeft, int marketsTotal, int result,
                               int myTeam, int turretPhase, int turretSecondsLeft, int level, int changeoverTicks, int goalKind, int goalX, int goalZ, boolean goalUnder,
                               boolean wayDown, int downX, int downZ,
                               List<Integer> fallenLots, List<BoardEntry> board)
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
        buf.writeVarInt(myTeam);
        buf.writeVarInt(turretPhase);
        buf.writeVarInt(turretSecondsLeft);
        buf.writeVarInt(level);
        buf.writeVarInt(changeoverTicks);
        buf.writeVarInt(goalKind);
        buf.writeInt(goalX);
        buf.writeInt(goalZ);
        buf.writeBoolean(goalUnder);
        buf.writeBoolean(wayDown);
        buf.writeInt(downX);
        buf.writeInt(downZ);
        buf.writeVarInt(fallenLots.size());
        for (int i : fallenLots) buf.writeVarInt(i);
        BoardEntry.writeList(buf, board);
    }

    private static MatchSyncPayload read(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        int ticksLeft = buf.readVarInt(), zombies = buf.readVarInt(), humans = buf.readVarInt();
        int dl = buf.readVarInt(), dt = buf.readVarInt(), ml = buf.readVarInt(), mt = buf.readVarInt();
        int result = buf.readVarInt(), team = buf.readVarInt();
        int turretPhase = buf.readVarInt(), turretSecondsLeft = buf.readVarInt();
        int level = buf.readVarInt(), changeover = buf.readVarInt();
        int goalKind = buf.readVarInt(), gx = buf.readInt(), gz = buf.readInt();
        boolean goalUnder = buf.readBoolean(), wayDown = buf.readBoolean();
        int dx = buf.readInt(), dz = buf.readInt();
        int n = Math.min(buf.readVarInt(), 256);
        List<Integer> fallen = new ArrayList<>(n);
        for (int i = 0; i < n; i++) fallen.add(buf.readVarInt());
        return new MatchSyncPayload(active, ticksLeft, zombies, humans, dl, dt, ml, mt, result, team, turretPhase, turretSecondsLeft, level, changeover, goalKind, gx, gz, goalUnder, wayDown, dx, dz, fallen, BoardEntry.readList(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
