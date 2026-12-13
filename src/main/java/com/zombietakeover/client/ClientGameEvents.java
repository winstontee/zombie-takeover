package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.match.Team;
import com.zombietakeover.net.ClientMatchData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = ZombieTakeover.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {}

    /** Zombie-team players get the zombie skin while the match runs. */
    private static boolean zombieLook(AbstractClientPlayer p) {
        return ClientMatchData.active() && !p.isSpectator() && ClientMatchData.teamOf(p.getUUID()) == Team.ZOMBIE;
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
        r.renderZombieArm(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), p, event.getArm() == HumanoidArm.RIGHT);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (com.zombietakeover.client.dev.ShotDirector.enabled()) com.zombietakeover.client.dev.ShotDirector.onTick(event);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        while (ClientModEvents.LEADERBOARD.consumeClick()) {
            if (ClientMatchData.latest != null) mc.setScreen(new LeaderboardScreen());
        }
        while (ClientModEvents.CHOOSE_SIDE.consumeClick()) {
            if (ClientMatchData.latest != null && ClientMatchData.myTeam() == Team.NONE) mc.setScreen(new TeamSelectScreen());
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMatchData.clear();
    }
}
