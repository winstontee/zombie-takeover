package com.zombietakeover.debug;

import com.zombietakeover.item.GunController;
import com.zombietakeover.item.GunItem;
import com.zombietakeover.item.GunStats;
import com.zombietakeover.item.MagazineItemData;
import net.minecraft.server.level.ServerPlayer;

/** Self-test helper: pulls a fake player's trigger through the real gun controller, one simulated tick at a time. */
final class GunDrive {
    private static long clock = 5_000_000L;

    private GunDrive() {}

    /** Start fresh with whatever gun is in the main hand. */
    static void begin(ServerPlayer p) {
        GunController.clear(p);
        clock += 200;
        GunController.tick(p, clock++);
    }

    static void hold(ServerPlayer p, int ticks) {
        GunController.setTrigger(p, true);
        for (int i = 0; i < ticks; i++) GunController.tick(p, clock++);
    }

    static void release(ServerPlayer p) {
        GunController.setTrigger(p, false);
        GunController.tick(p, clock++);
    }

    static void click(ServerPlayer p) {
        hold(p, 1);
        release(p);
    }

    /** Shots left in the gun in hand. */
    static int mag(ServerPlayer p) {
        var stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof GunItem g)) return -1;
        return MagazineItemData.get(stack, GunStats.of(g.gun()));
    }
}
