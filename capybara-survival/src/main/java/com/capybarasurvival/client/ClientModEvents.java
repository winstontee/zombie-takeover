package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.net.ClientRunData;
import com.capybarasurvival.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = CapybaraSurvival.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    static CapybaraPlayerRenderer playerRenderer;

    private ClientModEvents() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ClientRunData.onWetlandsChanged = () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.refreshDimensions();
        };
        ClientRunData.onAlarm = RunHud::alarm;
        // the stats screen usually arrives before the death screen opens (see ClientGameEvents); this covers the other order
        ClientRunData.onRunEnd = p -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof DeathScreen) mc.setScreen(new RunStatsScreen(p));
        };
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WILD_CAPYBARA.get(), Renderers.Capybara::new);
        event.registerEntityRenderer(ModEntities.JAGUAR.get(), ctx -> new Renderers.BigCat<>(ctx, "jaguar", 1.1f));
        event.registerEntityRenderer(ModEntities.PUMA.get(), ctx -> new Renderers.BigCat<>(ctx, "puma", 1.0f));
        event.registerEntityRenderer(ModEntities.CAIMAN.get(), Renderers.CaimanRenderer::new);
        event.registerEntityRenderer(ModEntities.ANACONDA.get(), Renderers.AnacondaRenderer::new);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CapybaraModel.LAYER, CapybaraModel::createLayer);
        event.registerLayerDefinition(BigCatModel.LAYER, BigCatModel::createLayer);
        event.registerLayerDefinition(CaimanModel.LAYER, CaimanModel::createLayer);
        event.registerLayerDefinition(AnacondaModel.LAYER, AnacondaModel::createLayer);
    }

    @SubscribeEvent
    public static void playerRenderer(EntityRenderersEvent.AddLayers event) {
        playerRenderer = new CapybaraPlayerRenderer(event.getContext());
    }

    @SubscribeEvent
    public static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(CapybaraSurvival.id("run_hud"), RunHud::render);
    }
}
