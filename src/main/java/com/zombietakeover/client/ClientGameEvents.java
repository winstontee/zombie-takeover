package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.HordeCommandPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ZombieTakeover.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {}

    private static boolean zombieLook(AbstractClientPlayer p) {
        return ClientMatchData.active() && !p.isSpectator() && !p.isCreative();
    }

    private static ZombiePlayerRenderer rendererFor(AbstractClientPlayer p) {
        return "slim".equals(p.getSkin().model().id()) ? ClientModEvents.slim : ClientModEvents.wide;
    }

    @SubscribeEvent
    public static void renderPlayer(RenderPlayerEvent.Pre event) {
        if (event.getRenderer() instanceof ZombiePlayerRenderer) return;
        if (!(event.getEntity() instanceof AbstractClientPlayer p) || !zombieLook(p)) return;
        ZombiePlayerRenderer r = rendererFor(p);
        if (r == null) return;
        event.setCanceled(true);
        r.render(p, p.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    @SubscribeEvent
    public static void renderArm(RenderArmEvent event) {
        AbstractClientPlayer p = event.getPlayer();
        if (!zombieLook(p)) return;
        ZombiePlayerRenderer r = rendererFor(p);
        if (r == null) return;
        event.setCanceled(true);
        if (event.getArm() == HumanoidArm.RIGHT) r.renderRightHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), p);
        else r.renderLeftHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), p);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        while (ClientModEvents.RALLY.consumeClick()) send(ZombieFollower.Order.FOLLOW);
        while (ClientModEvents.HOLD.consumeClick()) send(ZombieFollower.Order.HOLD);
        while (ClientModEvents.CHARGE.consumeClick()) send(ZombieFollower.Order.CHARGE);
    }

    private static void send(ZombieFollower.Order order) {
        if (!ClientMatchData.active()) return;
        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.player.pick(64.0, 1.0f, false);
        BlockPos target = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK
                ? b.getBlockPos()
                : BlockPos.containing(mc.player.getEyePosition().add(mc.player.getLookAngle().scale(32)));
        PacketDistributor.sendToServer(new HordeCommandPayload(order, target));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMatchData.clear();
    }
}
