package com.zombietakeover.client;

import com.zombietakeover.item.Ads;
import com.zombietakeover.item.GunItem;
import com.zombietakeover.item.GunStats;
import com.zombietakeover.net.AimPayload;
import com.zombietakeover.net.ReloadPayload;
import com.zombietakeover.net.ReloadStartedPayload;
import com.zombietakeover.net.TriggerPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Your own gun on the client: reports the trigger (left mouse) and aim (right mouse) to the server when they change,
 * sends R presses, and keeps the aim-down-sights and reload animation clocks.
 */
public final class ClientGun {
    private static boolean triggerSent, aimSent;
    private static float adsPrev, adsNow;
    private static long reloadStart = -1;
    private static int reloadTicks;

    private ClientGun() {}

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            triggerSent = aimSent = false;
            adsPrev = adsNow = 0f;
            reloadStart = -1;
            return;
        }
        boolean holding = held(p) != null && !p.isSpectator();
        if (!holding) reloadStart = -1;
        boolean free = mc.screen == null;
        boolean trigger = holding && free && mc.options.keyAttack.isDown();
        boolean aim = holding && free && mc.options.keyUse.isDown() && !reloading();
        if (trigger != triggerSent) {
            PacketDistributor.sendToServer(new TriggerPayload(trigger));
            triggerSent = trigger;
        }
        if (aim != aimSent) {
            PacketDistributor.sendToServer(new AimPayload(aim));
            aimSent = aim;
        }
        adsPrev = adsNow;
        adsNow = Ads.progress(adsNow, aim);
        while (ClientModEvents.RELOAD.consumeClick()) {
            if (holding && free) PacketDistributor.sendToServer(ReloadPayload.INSTANCE);
        }
    }

    static void onReload(ReloadStartedPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.ticks() <= 0 || mc.level == null) {
            reloadStart = -1;
            return;
        }
        reloadStart = mc.level.getGameTime();
        reloadTicks = p.ticks();
    }

    /** The gun in your main hand, or null. */
    static @Nullable GunItem held(LocalPlayer p) {
        ItemStack s = p.getMainHandItem();
        return s.getItem() instanceof GunItem g ? g : null;
    }

    static @Nullable GunStats heldStats() {
        LocalPlayer p = Minecraft.getInstance().player;
        GunItem g = p == null ? null : held(p);
        return g == null ? null : GunStats.of(g.gun());
    }

    /** 0 at the hip, 1 fully aimed. */
    public static float ads(float partial) { return adsPrev + (adsNow - adsPrev) * partial; }

    public static boolean reloading() { return reloadStart >= 0; }

    /** How far through the reload, 0..1, or -1 when not reloading. */
    public static float reload(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (reloadStart < 0 || mc.level == null || reloadTicks <= 0) return -1f;
        float r = (mc.level.getGameTime() - reloadStart + partial) / reloadTicks;
        return Math.max(0f, Math.min(1f, r));
    }
}
