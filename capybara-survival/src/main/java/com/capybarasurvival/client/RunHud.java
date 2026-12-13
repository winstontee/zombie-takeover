package com.capybarasurvival.client;

import com.capybarasurvival.net.AlarmPayload;
import com.capybarasurvival.net.ClientRunData;
import com.capybarasurvival.net.RunSyncPayload;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.rules.Compass;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Top-left: day and best run, the latest alarm for 5 seconds. Centre: the break-free meter while grabbed. */
public final class RunHud {
    static final long ALARM_MILLIS = 5000;
    private static @Nullable AlarmPayload alarm;
    private static long alarmAt;

    private RunHud() {}

    static void alarm(AlarmPayload p) {
        alarm = p;
        alarmAt = System.currentTimeMillis();
    }

    static void clear() { alarm = null; }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        RunSyncPayload run = ClientRunData.latest;
        if (!CapybaraPlayer.clientWetlands || run == null || mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;
        g.drawString(font, Component.translatable("hud.capybarasurvival.day", run.day()), 6, 6, 0xFFFFFF);
        g.drawString(font, Component.translatable(run.best() == 1 ? "hud.capybarasurvival.best_one" : "hud.capybarasurvival.best", run.best()), 6, 17, 0xBBBBBB);

        AlarmPayload a = alarm;
        if (a != null && System.currentTimeMillis() - alarmAt < ALARM_MILLIS) {
            String arrow = Compass.arrow(a.x() - mc.player.getX(), a.z() - mc.player.getZ(), mc.player.getYRot());
            Component who = Component.translatable("entity.capybarasurvival." + a.kind());
            boolean flash = (System.currentTimeMillis() - alarmAt) / 250 % 2 == 0;
            g.drawString(font, Component.translatable("hud.capybarasurvival.alarm", who, arrow), 6, 30, flash ? 0xFF5555 : 0xFFAA00);
        }

        if (run.grabbed()) {
            int cx = g.guiWidth() / 2, y = g.guiHeight() / 2 + 24;
            Component msg = Component.translatable("hud.capybarasurvival.break_free");
            g.drawString(font, msg, cx - font.width(msg) / 2, y, 0xFFFFFF);
            float progress = Math.max(run.grabProgress(), ClientGameEvents.mashProgress());
            int w = 100, filled = Mth.clamp(Math.round(progress * w), 0, w);
            g.fill(cx - w / 2 - 1, y + 11, cx + w / 2 + 1, y + 18, 0xFF000000);
            g.fill(cx - w / 2, y + 12, cx - w / 2 + filled, y + 17, 0xFF55FF55);
        }
    }
}
