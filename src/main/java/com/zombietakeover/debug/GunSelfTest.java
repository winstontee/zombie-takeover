package com.zombietakeover.debug;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.zombietakeover.entity.Bullet;
import com.zombietakeover.item.GunController;
import com.zombietakeover.item.GunStats;
import com.zombietakeover.item.Gun;
import com.zombietakeover.item.MagazineItemData;
import com.zombietakeover.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.slf4j.Logger;

import java.util.UUID;

/**
 * {@code /zombietakeover selftest_guns}: drives the server side of the trigger, magazine and reload with a fake player,
 * stepping the gun controller tick by tick, high in the sky where nothing can be hit.
 */
final class GunSelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static int failures;

    private GunSelfTest() {}

    private static void check(CommandSourceStack src, boolean ok, String name, String detail) {
        if (!ok) failures++;
        String line = (ok ? "SELFTEST PASS " : "SELFTEST FAIL ") + name + (ok ? "" : ": " + detail);
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    static int run(CommandSourceStack src) {
        failures = 0;
        ServerLevel level = src.getServer().overworld();
        ServerPlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000003a1"), "zt_gunner"));
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(0.5, 300, 0.5, 0, -90);
        p.getInventory().clearContent();
        p.getInventory().selected = 0;
        p.getInventory().setItem(0, new ItemStack(ModItems.RIFLE.get()));
        p.getInventory().setItem(1, new ItemStack(ModItems.BULLET.get(), 64));
        p.getInventory().setItem(2, new ItemStack(ModItems.ENERGY_CELL.get(), 10));
        GunController.clear(p);
        GunStats rifle = GunStats.of(Gun.RIFLE);
        long t = 1000;

        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 10, "mag_starts_full", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle));

        int bulletsBefore = level.getEntitiesOfClass(Bullet.class, new AABB(-20, 280, -20, 20, 330, 20)).size();
        GunController.setTrigger(p, true);
        GunController.tick(p, t++);
        int bulletsAfter = level.getEntitiesOfClass(Bullet.class, new AABB(-20, 280, -20, 20, 330, 20)).size();
        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 9 && bulletsAfter == bulletsBefore + 1,
                "trigger_fires_and_spends", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle) + " bullets " + bulletsBefore + "->" + bulletsAfter);
        check(src, p.getInventory().countItem(ModItems.BULLET.get()) == 64, "shot_comes_from_magazine", "bag " + p.getInventory().countItem(ModItems.BULLET.get()));

        for (int i = 0; i < 15; i++) GunController.tick(p, t++);
        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 9, "single_needs_new_click", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle));
        GunController.setTrigger(p, false);
        GunController.tick(p, t++);

        MagazineItemData.set(p.getMainHandItem(), 0);
        GunController.requestReload(p);
        GunController.tick(p, t++);
        check(src, GunController.reloading(p), "reload_starts", "not reloading");
        GunController.setTrigger(p, true);
        GunController.tick(p, t++);
        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 0, "no_firing_while_reloading", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle));
        GunController.setTrigger(p, false);
        for (int i = 0; i < rifle.reloadTicks(); i++) GunController.tick(p, t++);
        check(src, !GunController.reloading(p) && MagazineItemData.get(p.getMainHandItem(), rifle) == 10
                        && p.getInventory().countItem(ModItems.BULLET.get()) == 54,
                "reload_fills_from_bullets", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle) + " bag " + p.getInventory().countItem(ModItems.BULLET.get()));

        MagazineItemData.set(p.getMainHandItem(), 3);
        GunController.requestReload(p);
        GunController.tick(p, t++);
        p.getInventory().selected = 1;
        for (int i = 0; i < rifle.reloadTicks() + 2; i++) GunController.tick(p, t++);
        p.getInventory().selected = 0;
        GunController.tick(p, t++);
        check(src, MagazineItemData.get(p.getInventory().getItem(0), rifle) == 3 && !GunController.reloading(p), "switching_item_cancels_reload",
                "mag " + MagazineItemData.get(p.getInventory().getItem(0), rifle) + " reloading " + GunController.reloading(p));

        MagazineItemData.set(p.getMainHandItem(), 0);
        t += 40;
        GunController.setTrigger(p, true);
        GunController.tick(p, t++);
        check(src, GunController.reloading(p), "empty_click_auto_reloads", "not reloading");
        GunController.setTrigger(p, false);
        GunController.clear(p);

        GunController.setAim(p, true);
        GunController.tick(p, t++);
        boolean slowed = p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(GunController.AIM_SLOW) != null;
        GunController.clear(p);
        boolean cleared = p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(GunController.AIM_SLOW) == null;
        check(src, slowed && cleared, "aim_slows_and_clears", "slowed " + slowed + " cleared " + cleared);

        GunController.setAim(p, true);
        GunController.tick(p, t++);
        p.getInventory().selected = 1;
        GunController.tick(p, t++);
        check(src, p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(GunController.AIM_SLOW) == null, "aim_slow_removed_on_switch", "still slowed");
        p.getInventory().selected = 0;

        p.setGameMode(GameType.CREATIVE);
        MagazineItemData.set(p.getMainHandItem(), 5);
        t += 40;
        GunController.setTrigger(p, true);
        GunController.tick(p, t++);
        GunController.setTrigger(p, false);
        GunController.tick(p, t++);
        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 5, "creative_spends_nothing", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle));

        p.setGameMode(GameType.SPECTATOR);
        t += 40;
        GunController.setTrigger(p, true);
        GunController.tick(p, t++);
        GunController.setTrigger(p, false);
        check(src, MagazineItemData.get(p.getMainHandItem(), rifle) == 5, "spectator_never_fires", "mag " + MagazineItemData.get(p.getMainHandItem(), rifle));

        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().setItem(0, new ItemStack(ModItems.MINIGUN.get()));
        GunStats mini = GunStats.of(Gun.MINIGUN);
        GunController.tick(p, t++);
        MagazineItemData.set(p.getMainHandItem(), 97);
        GunController.requestReload(p);
        for (int i = 0; i <= mini.reloadTicks(); i++) GunController.tick(p, t++);
        check(src, MagazineItemData.get(p.getMainHandItem(), mini) == 100 && p.getInventory().countItem(ModItems.ENERGY_CELL.get()) == 9,
                "minigun_reload_takes_one_cell", "mag " + MagazineItemData.get(p.getMainHandItem(), mini) + " cells " + p.getInventory().countItem(ModItems.ENERGY_CELL.get()));

        GunController.clear(p);
        p.getInventory().clearContent();
        level.getEntitiesOfClass(Bullet.class, new AABB(-20, 280, -20, 20, 330, 20)).forEach(b -> b.discard());
        LOG.info("SELFTEST_GUNS " + (failures == 0 ? "ok" : "failures=" + failures));
        return failures == 0 ? 1 : 0;
    }
}
