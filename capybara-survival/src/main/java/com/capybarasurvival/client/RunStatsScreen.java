package com.capybarasurvival.client;

import com.capybarasurvival.net.ClientRunData;
import com.capybarasurvival.net.RunEndPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shown instead of the death screen in the Wetlands: how the run went, and one way out: Play again. */
public class RunStatsScreen extends Screen {
    private final RunEndPayload end;
    private Button again;

    public RunStatsScreen(RunEndPayload end) {
        super(Component.translatable("screen.capybarasurvival.stats.title"));
        this.end = end;
    }

    @Override
    protected void init() {
        again = addRenderableWidget(Button.builder(Component.translatable("screen.capybarasurvival.stats.again"), b -> playAgain())
                .bounds(width / 2 - 60, height - 40, 120, 20).build());
    }

    private void playAgain() {
        if (minecraft == null || minecraft.player == null) return;
        again.active = false;
        ClientRunData.ended = null;
        minecraft.player.respawn();
        minecraft.setScreen(null);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.pose().pushPose();
        g.pose().scale(2f, 2f, 1f);
        g.drawCenteredString(font, title, width / 4, 12, 0xFF6B6B);
        g.pose().popPose();
        Component days = Component.translatable(end.days() == 1 ? "screen.capybarasurvival.stats.day" : "screen.capybarasurvival.stats.days", end.days());
        g.drawCenteredString(font, days, width / 2, 52, 0xFFFFFF);
        if (end.newBest()) g.drawCenteredString(font, Component.translatable("screen.capybarasurvival.stats.new_best"), width / 2, 64, 0xFFD54A);

        Component[][] rows = {
                {Component.translatable("stats.capybarasurvival.killed_by"), Component.translatable("death.capybarasurvival." + end.cause())},
                {Component.translatable("stats.capybarasurvival.grazed"), Component.literal(Integer.toString(end.grazed()))},
                {Component.translatable("stats.capybarasurvival.swum"), Component.literal(Integer.toString(end.blocksSwum()))},
                {Component.translatable("stats.capybarasurvival.alarms"), Component.literal(Integer.toString(end.alarms()))},
                {Component.translatable("stats.capybarasurvival.escapes"), Component.literal(Integer.toString(end.closeEscapes()))},
        };
        int y = 82, x = width / 2 - 110;
        g.fill(x, y - 4, x + 220, y + rows.length * 12 + 2, 0x90000000);
        for (Component[] r : rows) {
            g.drawString(font, r[0], x + 8, y, 0xBBBBBB, false);
            g.drawString(font, r[1], x + 212 - font.width(r[1]), y, 0xFFFFFF, false);
            y += 12;
        }
    }
}
