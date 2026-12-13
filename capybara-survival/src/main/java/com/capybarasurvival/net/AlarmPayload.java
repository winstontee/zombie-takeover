package com.capybarasurvival.net;

import com.capybarasurvival.CapybaraSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → nearby players: a capybara barked at a predator ({@code kind} is a PredatorKind key) at x,y,z. */
public record AlarmPayload(String kind, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<AlarmPayload> TYPE = new Type<>(CapybaraSurvival.id("alarm"));
    public static final StreamCodec<ByteBuf, AlarmPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AlarmPayload::kind,
            ByteBufCodecs.DOUBLE, AlarmPayload::x,
            ByteBufCodecs.DOUBLE, AlarmPayload::y,
            ByteBufCodecs.DOUBLE, AlarmPayload::z,
            AlarmPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
