package com.zombietakeover.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private static final String CATEGORY = "key.categories.zombietakeover";
    public static final KeyMapping LEADERBOARD = new KeyMapping("key.zombietakeover.leaderboard", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping CHOOSE_SIDE = new KeyMapping("key.zombietakeover.choose_side", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping RELOAD = new KeyMapping("key.zombietakeover.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    static ZombiePlayerRenderer wide;
    static ZombiePlayerRenderer slim;

    private ClientModEvents() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ClientMatchData.onTeamChoice = level2 -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            // Never interrupt another screen, except for the Level 2 pick, which can't wait.
            if (mc.screen == null || (level2 && !(mc.screen instanceof TeamSelectScreen))) mc.setScreen(new TeamSelectScreen(level2));
        };
        ClientMatchData.onMatchEnd = p -> Minecraft.getInstance().setScreen(new MatchStatsScreen(p));
        ClientMatchData.onGunShot = ClientGunFx::onShot;
        ClientMatchData.onReload = ClientGun::onReload;
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CIVILIAN.get(), ctx -> new HumanRenderer<>(ctx, HumanRenderer::civilianSkin));
        event.registerEntityRenderer(ModEntities.GUARD.get(), ctx -> new HumanRenderer<>(ctx, g -> HumanRenderer.skin("guard")));
        event.registerEntityRenderer(ModEntities.ZOMBIE_FOLLOWER.get(), ctx -> new HumanRenderer<>(ctx, z -> HumanRenderer.skin("zombie")));
        event.registerEntityRenderer(ModEntities.BULLET.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.5f, true));
        event.registerEntityRenderer(ModEntities.PINEAPPLE.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.0f, true));
        event.registerEntityRenderer(ModEntities.ROCKET.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.2f, true));
        event.registerEntityRenderer(ModEntities.FERAL_CAT.get(), FeralCatRenderer::new);
        event.registerEntityRenderer(ModEntities.ANTIDOTE_TURRET.get(), TurretRenderer::new);
        event.registerEntityRenderer(ModEntities.ANTIDOTE_DART.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.6f, true));
        event.registerEntityRenderer(ModEntities.THROWN_JUNK.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.75f, true));
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(TurretModel.LAYER, TurretModel::createLayer);
    }

    @SubscribeEvent
    public static void playerRenderers(EntityRenderersEvent.AddLayers event) {
        wide = new ZombiePlayerRenderer(event.getContext(), false);
        slim = new ZombiePlayerRenderer(event.getContext(), true);
    }

    @SubscribeEvent
    public static void itemExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(GunClientExtensions.INSTANCE, com.zombietakeover.registry.ModItems.RIFLE.get(),
                com.zombietakeover.registry.ModItems.LASER_GUN.get(), com.zombietakeover.registry.ModItems.PULSE_SMG.get(),
                com.zombietakeover.registry.ModItems.PLASMA_SHOTGUN.get(), com.zombietakeover.registry.ModItems.RAILGUN.get(),
                com.zombietakeover.registry.ModItems.FLAMETHROWER.get(), com.zombietakeover.registry.ModItems.FREEZE_RAY.get(),
                com.zombietakeover.registry.ModItems.MINIGUN.get(), com.zombietakeover.registry.ModItems.ROCKET_LAUNCHER.get(),
                com.zombietakeover.registry.ModItems.TESLA_GUN.get(), com.zombietakeover.registry.ModItems.AUTO_SHOTGUN.get());
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(LEADERBOARD);
        event.register(CHOOSE_SIDE);
        event.register(RELOAD);
    }

    @SubscribeEvent
    public static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ZombieTakeover.id("match_hud"), HudLayer::render);
        event.registerAboveAll(ZombieTakeover.id("minimap"), MinimapLayer::render);
        event.registerAboveAll(ZombieTakeover.id("ammo"), AmmoLayer::render);
    }
}
