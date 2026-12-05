package com.zombietakeover.client;

import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.MatchSyncPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Top-left match panel: clock, zombies vs people, depots and markets standing. */
public final class HudLayer {
    private HudLayer() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        MatchSyncPayload m = ClientMatchData.latest;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || !m.active() || mc.options.hideGui) return;
        Font font = mc.font;
        int secs = (m.ticksLeft() + 19) / 20;
        String clock = String.format("%d:%02d", secs / 60, secs % 60);
        int clockColor = secs <= 60 ? 0xFF5555 : 0xFFFFFF;
        boolean ahead = m.zombies() > m.humans();

        Component[] lines = {
                Component.translatable("hud.zombietakeover.time", clock),
                Component.translatable("hud.zombietakeover.zombies", m.zombies()),
                Component.translatable("hud.zombietakeover.people", m.humans()),
                Component.translatable("hud.zombietakeover.depots", m.depotsLeft(), m.depotsTotal()),
                Component.translatable("hud.zombietakeover.markets", m.marketsLeft(), m.marketsTotal()),
        };
        int[] colors = { clockColor, ahead ? 0x55FF55 : 0x88CC88, ahead ? 0xCCCCCC : 0xFFAA55,
                m.depotsLeft() == 0 ? 0x55FF55 : 0xFFFF55, m.marketsLeft() == 0 ? 0x55FF55 : 0xFFFF55 };

        int w = 0;
        for (Component c : lines) w = Math.max(w, font.width(c));
        int x = 6, y = 6, lh = font.lineHeight + 2;
        g.fill(x - 3, y - 3, x + w + 3, y + lines.length * lh + 1, 0x90000000);
        for (int i = 0; i < lines.length; i++) g.drawString(font, lines[i], x, y + i * lh, colors[i], true);
    }
}
