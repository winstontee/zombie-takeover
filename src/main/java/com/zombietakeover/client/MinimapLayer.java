package com.zombietakeover.client;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.Tile;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.Team;
import com.zombietakeover.net.ClientMatchData;
import com.zombietakeover.net.MatchSyncPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/** Top-right schematic map of the whole city, with you, other players and nearby people and zombies. */
public final class MinimapLayer {
    static final int SIZE = 112;
    static final double MOB_RADIUS = 40.0;
    static final double ENEMY_RADIUS = 24;

    private MinimapLayer() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        CityLayout city = ClientMatchData.layout;
        MatchSyncPayload m = ClientMatchData.latest;
        if (city == null || m == null || mc.player == null || mc.options.hideGui) return;

        int span = 2 * city.half() + 2;          // interior plus the wall ring
        double s = (double) SIZE / span;
        int x0 = g.guiWidth() - SIZE - 6, y0 = 6;
        int min = -city.half() - 1;

        g.fill(x0 - 2, y0 - 2, x0 + SIZE + 2, y0 + SIZE + 2, 0xC0000000);
        g.fill(x0, y0, x0 + SIZE, y0 + SIZE, 0xFF5A5F66);                 // walls
        g.fill(px(x0, -city.half(), min, s), px(y0, -city.half(), min, s),
                px(x0, city.half(), min, s), px(y0, city.half(), min, s), 0xFF3A3D42); // roads
        for (int[] run : yardRuns(city, min, s)) g.fill(x0 + run[0], y0 + run[1], x0 + run[2], y0 + run[1] + 1, 0xFF3E5A34);

        for (Lot lot : city.lots()) {
            boolean fallen = lot.isSupplySite() && m.fallenLots().contains(lot.index());
            int color = switch (lot.type()) {
                case HOUSE -> 0xFF8C7A5B;
                case PLAZA -> 0xFFB8B8B0;
                case GUARD_POST -> 0xFF4E6A8C;
                case MARKET -> fallen ? 0xFF5C4630 : 0xFFF0962E;
                case DEPOT -> fallen ? 0xFF33402A : 0xFF6FCF3A;
            };
            int lx0 = px(x0, lot.minX(), min, s), ly0 = px(y0, lot.minZ(), min, s);
            int lx1 = px(x0, lot.maxX() + 1, min, s), ly1 = px(y0, lot.maxZ() + 1, min, s);
            g.fill(lx0, ly0, lx1, ly1, color);
            if (fallen) {
                for (int i = 0; i < Math.min(lx1 - lx0, ly1 - ly0); i++) {
                    g.fill(lx0 + i, ly0 + i, lx0 + i + 1, ly0 + i + 1, 0xFFE0E0E0);
                    g.fill(lx1 - 1 - i, ly0 + i, lx1 - i, ly0 + i + 1, 0xFFE0E0E0);
                }
            }
        }

        // The antidote gun: a cyan square in the middle, pulsing while it fires.
        var turret = ClientMatchData.turretPhase();
        if (turret != com.zombietakeover.match.Momentum.Phase.DESTROYED) {
            boolean online = turret == com.zombietakeover.match.Momentum.Phase.ONLINE;
            int r = online ? 2 + (int) ((mc.level.getGameTime() / 4) % 3) : 1;
            int tx = px(x0, 0.5, min, s), ty = px(y0, 0.5, min, s);
            if (online) g.fill(tx - r - 1, ty - r - 1, tx + r + 1, ty + r + 1, 0xFF000000);
            g.fill(tx - r, ty - r, tx + r, ty + r, online ? 0xFF55FFFF : 0xFF3A8A8A);
        }

        // Nearby people and zombies.
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e.distanceToSqr(mc.player) > MOB_RADIUS * MOB_RADIUS) continue;
            int c;
            if (e instanceof ZombieFollower) c = 0xFF3FD23F;
            else if (e instanceof Guard) c = 0xFF2F7BFF;
            else if (e instanceof Civilian) c = 0xFFFFFFFF;
            else continue;
            dot(g, x0, y0, min, s, e.getX(), e.getZ(), 1, c);
        }
        // Teammates anywhere; enemy players only when close, so nobody can see where the other side spawned.
        Team mine = ClientMatchData.myTeam();
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.isSpectator()) continue;
            Team t = ClientMatchData.teamOf(p.getUUID());
            if (t == Team.NONE) continue;
            boolean teammate = mine != Team.NONE && t == mine;
            if (!teammate && p.distanceToSqr(mc.player) > ENEMY_RADIUS * ENEMY_RADIUS) continue;
            dot(g, x0, y0, min, s, p.getX(), p.getZ(), 2, 0xFF000000 | Board.teamColor(t.ordinal()));
        }
        // You: a dot with a heading tick.
        double yaw = Math.toRadians(mc.player.getYRot());
        int cx = px(x0, mc.player.getX(), min, s), cy = px(y0, mc.player.getZ(), min, s);
        for (int i = 2; i <= 5; i++) {
            int hx = cx + (int) Math.round(-Math.sin(yaw) * i), hy = cy + (int) Math.round(Math.cos(yaw) * i);
            g.fill(hx, hy, hx + 1, hy + 1, 0xFFFFFF55);
        }
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF000000);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFF55);
    }

    private static CityLayout runsFor;
    private static List<int[]> runs = List.of();

    /** Rows of map pixels {x0, y, x1} whose centre column is a yard; worked out once per city. */
    private static List<int[]> yardRuns(CityLayout city, int min, double s) {
        if (runsFor == city) return runs;
        List<int[]> out = new ArrayList<>();
        for (int py = 0; py < SIZE; py++) {
            int z = (int) Math.floor(min + (py + 0.5) / s), start = -1;
            for (int pxi = 0; pxi <= SIZE; pxi++) {
                boolean yard = pxi < SIZE && city.tileAt((int) Math.floor(min + (pxi + 0.5) / s), z) == Tile.YARD;
                if (yard && start < 0) start = pxi;
                if (!yard && start >= 0) { out.add(new int[]{start, py, pxi}); start = -1; }
            }
        }
        runsFor = city;
        runs = out;
        return out;
    }

    private static int px(int origin, double world, int min, double s) {
        return origin + (int) Math.floor((world - min) * s);
    }

    private static void dot(GuiGraphics g, int x0, int y0, int min, double s, double wx, double wz, int r, int color) {
        int x = px(x0, wx, min, s), y = px(y0, wz, min, s);
        if (x < x0 || y < y0 || x >= x0 + SIZE || y >= y0 + SIZE) return;
        g.fill(x - r / 2, y - r / 2, x - r / 2 + Math.max(1, r), y - r / 2 + Math.max(1, r), color);
    }
}
