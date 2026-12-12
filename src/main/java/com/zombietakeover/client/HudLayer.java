package com.zombietakeover.client;

import com.zombietakeover.match.Team;
import com.zombietakeover.net.BoardEntry;
import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.MatchSyncPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Top-left match panel: side, clock, zombies vs people, supplies, and the top three killers. */
public final class HudLayer {
    private HudLayer() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        MatchSyncPayload m = ClientMatchData.latest;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || mc.options.hideGui || (!m.active() && ClientMatchData.myTeam() == Team.NONE && m.board().isEmpty())) return;
        Font font = mc.font;
        Team team = ClientMatchData.myTeam();
        int secs = (m.ticksLeft() + 19) / 20;
        String clock = String.format("%d:%02d", secs / 60, secs % 60);
        boolean zombiesAhead = m.zombies() > m.humans();

        List<Component> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        add(lines, colors, team == Team.NONE ? Component.translatable("hud.zombietakeover.pick_side")
                : Component.translatable("hud.zombietakeover.you", Board.teamName(team.ordinal())), team == Team.NONE ? 0xFFFF55 : Board.teamColor(team.ordinal()));
        if (m.level() == 2) {
            add(lines, colors, Component.translatable("hud.zombietakeover.level2"), 0xFFAA00);
        }
        add(lines, colors, Component.translatable("hud.zombietakeover.time", clock), secs <= 60 ? 0xFF5555 : 0xFFFFFF);
        add(lines, colors, Component.translatable("hud.zombietakeover.zombies", m.zombies()), zombiesAhead ? 0x7CDB4A : 0x88AA88);
        add(lines, colors, Component.translatable("hud.zombietakeover.people", m.humans()), zombiesAhead ? 0x88AABB : 0x5BC8F5);
        if (m.level() == 2) {
            add(lines, colors, Component.translatable(m.changeoverTicks() > 0 ? "hud.zombietakeover.level2_wait"
                    : team == Team.ZOMBIE ? "hud.zombietakeover.level2_goal_zombie" : "hud.zombietakeover.level2_goal",
                    (m.changeoverTicks() + 19) / 20), 0xFFAA00);
            if (m.goalKind() != com.zombietakeover.match.Level2Guide.NONE && mc.player != null) {
                boolean survivor = m.goalKind() == com.zombietakeover.match.Level2Guide.SURVIVOR;
                double dx = m.goalX() + 0.5 - mc.player.getX(), dz = m.goalZ() + 0.5 - mc.player.getZ();
                int dist = com.zombietakeover.match.Compass.distance(dx, dz);
                String key = survivor ? "hud.zombietakeover.nearest_survivor" : "hud.zombietakeover.warehouse";
                Component where = dist <= (survivor ? 4 : 16) ? Component.translatable("hud.zombietakeover.here")
                        : Component.translatable(m.goalUnder() ? "hud.zombietakeover.way_under" : "hud.zombietakeover.way",
                        dist, Component.translatable("direction.zombietakeover." + com.zombietakeover.match.Compass.direction(dx, dz)));
                add(lines, colors, Component.translatable(key, where), survivor ? 0xFF55FF : 0x55FF55);
                if (m.wayDown()) {
                    double ex = m.downX() + 0.5 - mc.player.getX(), ez = m.downZ() + 0.5 - mc.player.getZ();
                    boolean below = com.zombietakeover.match.Level2Guide.underground(mc.player.getY());
                    int ed = com.zombietakeover.match.Compass.distance(ex, ez);
                    add(lines, colors, Component.translatable(below ? "hud.zombietakeover.way_up" : "hud.zombietakeover.way_down",
                            ed <= 2 ? Component.translatable("hud.zombietakeover.here")
                                    : Component.translatable("hud.zombietakeover.way", ed,
                                    Component.translatable("direction.zombietakeover." + com.zombietakeover.match.Compass.direction(ex, ez)))), 0xFFFFFF);
                }
            }
        } else {
        add(lines, colors, Component.translatable("hud.zombietakeover.depots", m.depotsLeft(), m.depotsTotal()), 0xFFFF55);
        add(lines, colors, Component.translatable("hud.zombietakeover.markets", m.marketsLeft(), m.marketsTotal()), 0xFFFF55);
        var turret = ClientMatchData.turretPhase();
        add(lines, colors, Component.translatable("hud.zombietakeover.turret_" + turret.name().toLowerCase(java.util.Locale.ROOT), m.turretSecondsLeft()),
                switch (turret) {
                    case ONLINE -> 0x55FFFF;
                    case COOLDOWN -> 0x88AABB;
                    case DESTROYED -> 0xAA5555;
                    default -> 0xAAAAAA;
                });
        }
        List<BoardEntry> board = m.board();
        if (!board.isEmpty()) {
            add(lines, colors, Component.translatable("hud.zombietakeover.top"), 0xAAAAAA);
            for (int i = 0; i < Math.min(3, board.size()); i++) {
                BoardEntry e = board.get(i);
                add(lines, colors, Component.literal((i + 1) + ". " + e.name() + "  " + e.kills()), Board.teamColor(e.team()));
            }
        }

        int w = 0;
        for (Component c : lines) w = Math.max(w, font.width(c));
        int x = 6, y = 6, lh = font.lineHeight + 2;
        g.fill(x - 3, y - 3, x + w + 3, y + lines.size() * lh + 1, 0x90000000);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x, y + i * lh, colors.get(i), true);
    }

    private static void add(List<Component> lines, List<Integer> colors, Component c, int color) {
        lines.add(c);
        colors.add(color);
    }
}
