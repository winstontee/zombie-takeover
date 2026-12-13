package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.net.BreakFreePayload;
import com.capybarasurvival.net.ClientRunData;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.rules.BreakFree;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = CapybaraSurvival.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    /** Our own count of jump presses during a grab, so the meter moves at once instead of on the next 1 s sync. */
    private static final BreakFree localMash = new BreakFree();
    private static boolean wasGrabbed;

    private ClientGameEvents() {}

    static float mashProgress() { return wasGrabbed ? localMash.progress() : 0f; }

    static boolean wetlands() { return CapybaraPlayer.clientWetlands; }

    @SubscribeEvent
    public static void renderPlayer(RenderPlayerEvent.Pre event) {
        CapybaraPlayerRenderer r = ClientModEvents.playerRenderer;
        if (!wetlands() || r == null || !(event.getEntity() instanceof AbstractClientPlayer p) || p.isSpectator()) return;
        event.setCanceled(true);
        r.render(p, p.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    /** Capybaras have no hands. */
    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        if (wetlands()) event.setCanceled(true);
    }

    /** Nothing to hold, so no hotbar. */
    @SubscribeEvent
    public static void guiLayer(RenderGuiLayerEvent.Pre event) {
        if (!wetlands()) return;
        if (event.getName().equals(VanillaGuiLayers.HOTBAR) || event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void screenOpening(ScreenEvent.Opening event) {
        if (!wetlands()) return;
        if (event.getNewScreen() instanceof InventoryScreen) event.setCanceled(true);
        else if (event.getNewScreen() instanceof DeathScreen && ClientRunData.ended != null) {
            event.setNewScreen(new RunStatsScreen(ClientRunData.ended));
        }
    }

    /** While held by an anaconda, every jump press is a struggle. Clicks are drained always so none pile up before a grab. */
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            // a player built before the Wetlands flag arrived (login, respawn) keeps the size it was born with until refreshed
            for (var p : mc.level.players()) {
                boolean small = Math.abs(p.getBbWidth() - CapybaraPlayer.SIZE.width()) < 1e-3f;
                if (small != CapybaraPlayer.hasCapybaraBody(p)) p.refreshDimensions();
            }
        }
        boolean grabbed = mc.player != null && wetlands() && ClientRunData.latest != null && ClientRunData.latest.grabbed();
        if (grabbed && !wasGrabbed) localMash.reset();
        wasGrabbed = grabbed;
        while (mc.options.keyJump.consumeClick()) {
            if (grabbed && mc.screen == null) {
                PacketDistributor.sendToServer(BreakFreePayload.INSTANCE);
                localMash.press(mc.level.getGameTime());
            }
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientRunData.clear();
        CapybaraPlayer.clientWetlands = false;
        RunHud.clear();
    }
}
