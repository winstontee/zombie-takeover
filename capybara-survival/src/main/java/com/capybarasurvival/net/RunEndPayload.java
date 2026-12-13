package com.capybarasurvival.net;

import com.capybarasurvival.CapybaraSurvival;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → the player who just died: the stats screen for the run that ended. {@code cause} is a DeathCause key. */
public record RunEndPayload(int days, boolean newBest, String cause, int grazed, int blocksSwum, int alarms, int closeEscapes)
        implements CustomPacketPayload {
    public static final Type<RunEndPayload> TYPE = new Type<>(CapybaraSurvival.id("run_end"));
    public static final StreamCodec<FriendlyByteBuf, RunEndPayload> CODEC = StreamCodec.ofMember(RunEndPayload::write, RunEndPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(days);
        buf.writeBoolean(newBest);
        buf.writeUtf(cause, 32);
        buf.writeVarInt(grazed);
        buf.writeVarInt(blocksSwum);
        buf.writeVarInt(alarms);
        buf.writeVarInt(closeEscapes);
    }

    private static RunEndPayload read(FriendlyByteBuf buf) {
        return new RunEndPayload(buf.readVarInt(), buf.readBoolean(), buf.readUtf(32), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
