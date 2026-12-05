package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    public static final double RALLY_RADIUS = 48.0;
    public static final double ORDER_RADIUS = 24.0;

    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var reg = event.registrar("1").optional();
        reg.playToClient(MatchSyncPayload.TYPE, MatchSyncPayload.CODEC, (payload, ctx) -> ClientMatchData.latest = payload);
        reg.playToServer(HordeCommandPayload.TYPE, HordeCommandPayload.CODEC, ModNetwork::handleCommand);
    }

    private static void handleCommand(HordeCommandPayload msg, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p) || !MatchManager.isZombiePlayer(p)) return;
        int n = command(p, msg.order(), msg.target());
        String key = "message.zombietakeover.order." + msg.order().name().toLowerCase(java.util.Locale.ROOT);
        p.displayClientMessage(Component.translatable(key, n).withStyle(ChatFormatting.DARK_GREEN), true);
    }

    /** Applies an order to the player's nearby zombies; returns how many obeyed. */
    public static int command(ServerPlayer p, ZombieFollower.Order order, BlockPos target) {
        double r = order == ZombieFollower.Order.FOLLOW ? RALLY_RADIUS : ORDER_RADIUS;
        List<ZombieFollower> horde = p.serverLevel().getEntities(ModEntities.ZOMBIE_FOLLOWER.get(),
                new AABB(p.blockPosition()).inflate(r),
                z -> z.isAlive() && (z.getOwner() == null || z.getOwner().equals(p.getUUID())));
        for (ZombieFollower z : horde) {
            if (z.getOwner() == null) z.setOwner(p.getUUID());
            switch (order) {
                case FOLLOW -> z.setOrder(order, null);
                case HOLD -> z.setOrder(order, z.blockPosition());
                case CHARGE -> z.setOrder(order, target.above());
            }
        }
        return horde.size();
    }
}
