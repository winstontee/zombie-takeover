package com.capybarasurvival.net;

import com.capybarasurvival.CapybaraSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the held player pressed jump. */
public record BreakFreePayload() implements CustomPacketPayload {
    public static final BreakFreePayload INSTANCE = new BreakFreePayload();
    public static final Type<BreakFreePayload> TYPE = new Type<>(CapybaraSurvival.id("break_free"));
    public static final StreamCodec<ByteBuf, BreakFreePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
