package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.ZombieFollower;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: a horde order, with the block the player was looking at (used by CHARGE). */
public record HordeCommandPayload(ZombieFollower.Order order, BlockPos target) implements CustomPacketPayload {
    public static final Type<HordeCommandPayload> TYPE = new Type<>(ZombieTakeover.id("horde_command"));
    public static final StreamCodec<FriendlyByteBuf, HordeCommandPayload> CODEC = StreamCodec.ofMember(HordeCommandPayload::write, HordeCommandPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(order);
        buf.writeBlockPos(target);
    }

    private static HordeCommandPayload read(FriendlyByteBuf buf) {
        return new HordeCommandPayload(buf.readEnum(ZombieFollower.Order.class), buf.readBlockPos());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
