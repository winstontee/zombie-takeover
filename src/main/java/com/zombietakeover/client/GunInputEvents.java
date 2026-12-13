package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.item.Ads;
import com.zombietakeover.item.GunStats;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** With a gun in hand: left mouse is the trigger and right mouse aims, so neither does its normal job; zoom and crosshair. */
@EventBusSubscriber(modid = ZombieTakeover.MODID, value = Dist.CLIENT)
public final class GunInputEvents {
    private GunInputEvents() {}

    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || ClientGun.held(mc.player) == null) return;
        boolean atBlock = mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
        if ((event.isAttack() && com.zombietakeover.item.GunControls.cancelsAttack(atBlock))
                || (event.isUseItem() && com.zombietakeover.item.GunControls.cancelsUse(atBlock))) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientGun.tick(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        if (!event.usedConfiguredFov()) return;
        GunStats s = ClientGun.heldStats();
        if (s == null) return;
        float ads = ClientGun.ads((float) event.getPartialTick());
        if (ads > 0f) event.setFOV(event.getFOV() * Ads.fov(s.zoom(), ads));
    }

    /** Scoped guns turn the view slower while zoomed in, so aim stays steady. */
    @SubscribeEvent
    public static void turn(CalculatePlayerTurnEvent event) {
        GunStats s = ClientGun.heldStats();
        if (s == null || s.zoom() > 0.5f) return;
        float ads = ClientGun.ads(1f);
        if (ads > 0f) event.setMouseSensitivity(event.getMouseSensitivity() * Ads.fov(s.zoom(), ads));
    }

    @SubscribeEvent
    public static void crosshair(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && ClientGun.heldStats() != null
                && ClientGun.ads(event.getPartialTick().getGameTimeDeltaPartialTick(true)) > 0.5f) {
            event.setCanceled(true);
        }
    }
}
