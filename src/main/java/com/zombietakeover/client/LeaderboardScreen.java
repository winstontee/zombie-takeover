package com.zombietakeover.client;

import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.MatchSyncPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Live kill leaderboard (L). */
public class LeaderboardScreen extends Screen {
    public LeaderboardScreen() {
        super(Component.translatable("screen.zombietakeover.leaderboard"));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        MatchSyncPayload m = ClientMatchData.latest;
        g.drawCenteredString(font, title, width / 2, 24, 0xFFFFFF);
        Board.draw(g, m == null ? List.of() : m.board(), width / 2, 44, (height - 70) / 13);
        g.drawCenteredString(font, Component.translatable("screen.zombietakeover.close_hint"), width / 2, height - 18, 0x888888);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ClientModEvents.LEADERBOARD.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
