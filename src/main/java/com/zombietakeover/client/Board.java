package com.zombietakeover.client;

import com.zombietakeover.match.Team;
import com.zombietakeover.net.BoardEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Draws the kill leaderboard table, shared by the L screen and the end-of-match screen. */
final class Board {
    static final int ZOMBIE_COLOR = 0x7CDB4A;
    static final int HUMAN_COLOR = 0x5BC8F5;

    private Board() {}

    static int teamColor(int team) {
        return team == Team.ZOMBIE.ordinal() ? ZOMBIE_COLOR : team == Team.HUMAN.ordinal() ? HUMAN_COLOR : 0xAAAAAA;
    }

    static Component teamName(int team) {
        return Component.translatable(team == Team.ZOMBIE.ordinal() ? "team.zombietakeover.zombie" : "team.zombietakeover.human");
    }

    /** Draws up to {@code maxRows} rows, centred on {@code cx}; returns the y below the table. */
    static int draw(GuiGraphics g, List<BoardEntry> board, int cx, int y, int maxRows) {
        Font font = Minecraft.getInstance().font;
        int w = 300, x = cx - w / 2;
        int cRank = x + 6, cName = x + 26, cTeam = x + 170, cKills = x + 238, cDeaths = x + 278;
        g.fill(x, y, x + w, y + 14, 0xC0202020);
        g.drawString(font, "#", cRank, y + 3, 0xBBBBBB, false);
        g.drawString(font, Component.translatable("board.zombietakeover.player"), cName, y + 3, 0xBBBBBB, false);
        g.drawString(font, Component.translatable("board.zombietakeover.team"), cTeam, y + 3, 0xBBBBBB, false);
        drawRight(g, font, Component.translatable("board.zombietakeover.kills"), cKills + 12, y + 3, 0xBBBBBB);
        drawRight(g, font, Component.translatable("board.zombietakeover.deaths"), cDeaths + 14, y + 3, 0xBBBBBB);
        y += 14;
        if (board.isEmpty()) {
            g.fill(x, y, x + w, y + 14, 0x90000000);
            g.drawCenteredString(font, Component.translatable("board.zombietakeover.empty"), cx, y + 3, 0x999999);
            return y + 14;
        }
        String me = Minecraft.getInstance().getUser().getName();
        for (int i = 0; i < Math.min(maxRows, board.size()); i++) {
            BoardEntry e = board.get(i);
            boolean mine = e.name().equals(me);
            g.fill(x, y, x + w, y + 13, mine ? 0xB0303818 : (i % 2 == 0 ? 0x90000000 : 0x80101010));
            int color = i == 0 && e.kills() > 0 ? 0xFFD54A : 0xFFFFFF;
            g.drawString(font, Integer.toString(i + 1), cRank, y + 3, color, false);
            g.drawString(font, font.plainSubstrByWidth(e.name(), 136), cName, y + 3, color, false);
            g.drawString(font, teamName(e.team()), cTeam, y + 3, teamColor(e.team()), false);
            drawRight(g, font, Component.literal(Integer.toString(e.kills())), cKills + 12, y + 3, color);
            drawRight(g, font, Component.literal(Integer.toString(e.deaths())), cDeaths + 14, y + 3, 0xCCCCCC);
            y += 13;
        }
        return y;
    }

    private static void drawRight(GuiGraphics g, Font font, Component c, int right, int y, int color) {
        g.drawString(font, c, right - font.width(c), y, color, false);
    }
}
