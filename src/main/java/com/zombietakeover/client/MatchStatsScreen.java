package com.zombietakeover.client;

import com.zombietakeover.match.MatchState;
import com.zombietakeover.match.Team;
import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.MatchEndPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** End-of-match summary: winner, match stats and the full leaderboard. */
public class MatchStatsScreen extends Screen {
    private final MatchEndPayload end;

    public MatchStatsScreen(MatchEndPayload end) {
        super(Component.translatable("screen.zombietakeover.stats.title"));
        this.end = end;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(width / 2 - 125, height - 30, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.zombietakeover.stats.new_match"), b -> {
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.zombietakeover.net.NewMatchPayload());
                    onClose();
                }).bounds(width / 2 + 5, height - 30, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        boolean zombiesWon = end.result() == MatchState.Result.ZOMBIES.ordinal();
        Team mine = ClientMatchData.myTeam();
        Component headline = Component.translatable(zombiesWon ? "title.zombietakeover.zombies_win" : "title.zombietakeover.humans_win");
        g.pose().pushPose();
        g.pose().scale(2f, 2f, 1f);
        g.drawCenteredString(font, headline, width / 4, 8, zombiesWon ? Board.ZOMBIE_COLOR : Board.HUMAN_COLOR);
        g.pose().popPose();
        if (end.level() == 2) g.drawCenteredString(font, Component.translatable("hud.zombietakeover.level2"), width / 2, 26, 0xFFAA00);
        if (mine != Team.NONE) {
            boolean won = (mine == Team.ZOMBIE) == zombiesWon;
            g.drawCenteredString(font, Component.translatable(won ? "screen.zombietakeover.stats.you_won" : "screen.zombietakeover.stats.you_lost"),
                    width / 2, 36, won ? 0xFFD54A : 0xFF6B6B);
        }

        int secs = end.ticksPlayed() / 20;
        Component[][] rows = {
                {Component.translatable("stats.zombietakeover.time"), Component.literal(String.format("%d:%02d", secs / 60, secs % 60))},
                {Component.translatable("stats.zombietakeover.final"), Component.translatable("stats.zombietakeover.final_value", end.zombies(), end.humans())},
                {Component.translatable("stats.zombietakeover.infected"), Component.literal(Integer.toString(end.infections()))},
                {Component.translatable("stats.zombietakeover.destroyed"), Component.literal(Integer.toString(end.zombiesDestroyed()))},
                {Component.translatable("stats.zombietakeover.cured"), Component.literal(Integer.toString(end.cures()))},
                {Component.translatable("stats.zombietakeover.turret"), end.turretDestroyedAtTicks() < 0
                        ? Component.translatable("stats.zombietakeover.turret_standing")
                        : Component.translatable("stats.zombietakeover.turret_destroyed_at",
                                String.format("%d:%02d", end.turretDestroyedAtTicks() / 1200, end.turretDestroyedAtTicks() / 20 % 60))},
                {Component.translatable("stats.zombietakeover.depots"), Component.literal(end.depotsFallen() + " / " + end.depotsTotal())},
                {Component.translatable("stats.zombietakeover.markets"), Component.literal(end.marketsFallen() + " / " + end.marketsTotal())},
        };
        int y = 54, x = width / 2 - 150;
        g.fill(x, y - 4, x + 300, y + rows.length * 12 + 2, 0x90000000);
        for (Component[] r : rows) {
            g.drawString(font, r[0], x + 8, y, 0xBBBBBB, false);
            g.drawString(font, r[1], x + 292 - font.width(r[1]), y, 0xFFFFFF, false);
            y += 12;
        }
        y += 12;
        g.drawCenteredString(font, Component.translatable("screen.zombietakeover.leaderboard"), width / 2, y, 0xFFFFFF);
        Board.draw(g, end.board(), width / 2, y + 12, Math.max(1, (height - y - 60) / 13));
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
