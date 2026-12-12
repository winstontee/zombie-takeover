package com.zombietakeover.client;

import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.Lot;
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

        for (Lot lot : city.lots()) {
            boolean fallen = lot.isSupplySite() && m.fallenLots().contains(lot.index());
            int color = switch (lot.type()) {
                case HOUSE -> MapKey.HOUSE;
                case PLAZA -> MapKey.PLAZA;
                case GUARD_POST -> MapKey.TOWER;
                case MARKET -> fallen ? MapKey.MARKET_FALLEN : MapKey.MARKET;
                case DEPOT -> fallen ? MapKey.DEPOT_FALLEN : MapKey.DEPOT;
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
            g.fill(tx - r, ty - r, tx + r, ty + r, online ? MapKey.TURRET : 0xFF3A8A8A);
        }

        // Nearby people and zombies.
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e.distanceToSqr(mc.player) > MOB_RADIUS * MOB_RADIUS) continue;
            int c;
            if (e instanceof ZombieFollower) c = MapKey.ZOMBIE;
            else if (e instanceof Guard) c = MapKey.GUARD;
            else if (e instanceof Civilian) c = MapKey.PERSON;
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
        // Level 2: where to go (magenta, blinking) and the nearest way up or down (cyan).
        if (m.goalKind() != com.zombietakeover.match.Level2Guide.NONE) {
            if (m.wayDown()) {
                dot(g, x0, y0, min, s, m.downX() + 0.5, m.downZ() + 0.5, 4, 0xFF000000);
                dot(g, x0, y0, min, s, m.downX() + 0.5, m.downZ() + 0.5, 2, MapKey.WAY);
            }
            boolean blink = (mc.level.getGameTime() / 10) % 2 == 0;
            dot(g, x0, y0, min, s, m.goalX() + 0.5, m.goalZ() + 0.5, 5, 0xFF000000);
            dot(g, x0, y0, min, s, m.goalX() + 0.5, m.goalZ() + 0.5, 3, blink ? MapKey.TARGET : 0xFFAA00AA);
        }
        // You: a dot with a heading tick.
        double yaw = Math.toRadians(mc.player.getYRot());
        int cx = px(x0, mc.player.getX(), min, s), cy = px(y0, mc.player.getZ(), min, s);
        for (int i = 2; i <= 5; i++) {
            int hx = cx + (int) Math.round(-Math.sin(yaw) * i), hy = cy + (int) Math.round(Math.cos(yaw) * i);
            g.fill(hx, hy, hx + 1, hy + 1, MapKey.YOU);
        }
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF000000);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, MapKey.YOU);
        drawKey(g, mc.font, x0, y0 + SIZE + 4, m.level());
    }

    /** The colour key under the map: two columns of small text, or one if the labels are too long for two. */
    private static void drawKey(GuiGraphics g, net.minecraft.client.gui.Font font, int x0, int top, int level) {
        final float scale = 0.75f;
        java.util.List<MapKey.Entry> key = MapKey.entries(level);
        int maxW = 0;
        for (MapKey.Entry e : key) maxW = Math.max(maxW, font.width(net.minecraft.network.chat.Component.translatable(e.langKey())));
        int colW = SIZE / 2;
        int cols = 6 + Math.round(maxW * scale) <= colW - 2 ? 2 : 1;
        int rowH = 8;
        int rows = (key.size() + cols - 1) / cols;
        g.fill(x0 - 2, top - 2, x0 + SIZE + 2, top + rows * rowH + 1, 0xC0000000);
        for (int i = 0; i < key.size(); i++) {
            MapKey.Entry e = key.get(i);
            int x = x0 + (i % cols) * colW, y = top + (i / cols) * rowH;
            g.fill(x, y, x + 5, y + 5, 0xFF000000);
            g.fill(x + 1, y + 1, x + 4, y + 4, e.color());
            g.pose().pushPose();
            g.pose().translate(x + 6, y, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(font, net.minecraft.network.chat.Component.translatable(e.langKey()), 0, 0, 0xFFDDDDDD, false);
            g.pose().popPose();
        }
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
