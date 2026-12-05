package com.zombietakeover.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private static final String CATEGORY = "key.categories.zombietakeover";
    public static final KeyMapping RALLY = new KeyMapping("key.zombietakeover.rally", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping HOLD = new KeyMapping("key.zombietakeover.hold", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    public static final KeyMapping CHARGE = new KeyMapping("key.zombietakeover.charge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    static ZombiePlayerRenderer wide;
    static ZombiePlayerRenderer slim;

    private ClientModEvents() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CIVILIAN.get(), ctx -> new HumanRenderer<>(ctx, HumanRenderer::civilianSkin));
        event.registerEntityRenderer(ModEntities.GUARD.get(), ctx -> new HumanRenderer<>(ctx, g -> HumanRenderer.skin("guard")));
        event.registerEntityRenderer(ModEntities.ZOMBIE_FOLLOWER.get(), ctx -> new HumanRenderer<>(ctx, z -> HumanRenderer.skin("zombie")));
        event.registerEntityRenderer(ModEntities.BULLET.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.5f, true));
    }

    @SubscribeEvent
    public static void playerRenderers(EntityRenderersEvent.AddLayers event) {
        wide = new ZombiePlayerRenderer(event.getContext(), false);
        slim = new ZombiePlayerRenderer(event.getContext(), true);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(RALLY);
        event.register(HOLD);
        event.register(CHARGE);
    }

    @SubscribeEvent
    public static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ZombieTakeover.id("match_hud"), HudLayer::render);
    }
}
