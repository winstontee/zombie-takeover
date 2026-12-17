package com.zombietakeover.client;

import com.zombietakeover.match.Team;
import com.zombietakeover.net.ChooseTeamPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** "Zombie or Human?" shown when joining a Zombie City. */
public class TeamSelectScreen extends Screen {
    public TeamSelectScreen() {
        super(Component.translatable("screen.zombietakeover.choose.title"));
    }

    @Override
    protected void init() {
        int bw = 150, gap = 20, y = height / 2 + 18;
        int left = width / 2 - bw - gap / 2, right = width / 2 + gap / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.zombietakeover.choose.zombie"), b -> pick(Team.ZOMBIE))
                .bounds(left, y, bw, 24).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.zombietakeover.choose.human"), b -> pick(Team.HUMAN))
                .bounds(right, y, bw, 24).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.zombietakeover.choose.creative"), b -> {
                    PacketDistributor.sendToServer(new com.zombietakeover.net.GoCreativePayload());
                    onClose();
                }).bounds(width / 2 - 75, y + 34, 150, 20).build());
    }

    private void pick(Team team) {
        PacketDistributor.sendToServer(new ChooseTeamPayload(team.ordinal()));
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int bw = 150, gap = 20;
        int lc = width / 2 - gap / 2 - bw / 2, rc = width / 2 + gap / 2 + bw / 2;
        g.drawCenteredString(font, title, width / 2, height / 2 - 76, 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("screen.zombietakeover.choose.subtitle"), width / 2, height / 2 - 62, 0xAAAAAA);
        drawBlurb(g, "screen.zombietakeover.choose.zombie_desc", lc, height / 2 - 40, Board.ZOMBIE_COLOR);
        drawBlurb(g, "screen.zombietakeover.choose.human_desc", rc, height / 2 - 40, Board.HUMAN_COLOR);
        g.drawCenteredString(font, Component.translatable("screen.zombietakeover.choose.final"), width / 2, height / 2 + 78, 0x888888);
        g.drawCenteredString(font, Component.translatable("screen.zombietakeover.choose.creative_desc"), width / 2, height / 2 + 90, 0x888888);
    }

    private void drawBlurb(GuiGraphics g, String key, int cx, int y, int color) {
        var lines = font.split(Component.translatable(key), 150);
        for (int i = 0; i < lines.size(); i++) g.drawCenteredString(font, lines.get(i), cx, y + i * 10, color);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
