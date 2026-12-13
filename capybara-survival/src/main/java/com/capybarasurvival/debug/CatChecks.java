package com.capybarasurvival.debug;

import com.capybarasurvival.entity.Jaguar;
import com.capybarasurvival.entity.Puma;
import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.registry.ModEntities;
import com.capybarasurvival.rules.DeathCause;
import com.capybarasurvival.rules.RunStats;
import com.capybarasurvival.run.RunManager;
import com.capybarasurvival.player.CapybaraPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.List;

/** Selftest checks for Task 6: jaguar and puma. Each arena is far enough from the others that no predator sees into another. */
final class CatChecks {
    private CatChecks() {}

    /** Arena {@code i}: 40×40, in a row 120 blocks south of spawn, 80 blocks apart. */
    static BlockPos arena(BlockPos sky, int i) { return sky.offset(i * 80, 0, 120); }

    static void water(ServerLevel level, BlockPos from, int dx, int dz) {
        for (int x = 0; x < dx; x++) for (int z = 0; z < dz; z++) {
            level.setBlockAndUpdate(from.offset(x, 0, z), Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(from.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        }
    }

    static void run(ServerLevel level, BlockPos sky) {
        List<Entity> cleanup = new ArrayList<>();
        for (int i = 0; i < 6; i++) SelfTest.arena(level, arena(sky, i), 40, Blocks.GRASS_BLOCK.defaultBlockState());
        // Arena 2 has a pool in the middle, arena 3 a 4-wide channel right across, arena 5 a pool on one side.
        water(level, arena(sky, 2).offset(18, 0, 18), 6, 6);
        water(level, arena(sky, 3).offset(18, 0, 0), 4, 40);
        water(level, arena(sky, 5).offset(30, 0, 14), 8, 12);

        SelfTest.later(5, () -> {
            SelfTest.timeOfDay(level, 1000); // morning
            // Arena 0 (day): a jaguar only takes capybaras within 6 blocks.
            BlockPos a = arena(sky, 0).above();
            Jaguar dayJaguar = SelfTest.spawn(level, ModEntities.JAGUAR.get(), a.offset(20, 0, 20), false);
            WildCapybara far = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), a.offset(30, 0, 20), true);
            cleanup.add(dayJaguar);
            cleanup.add(far);
            SelfTest.later(30, () -> {
                SelfTest.check(dayJaguar.getTarget() == null, "jaguar_day_ignores_10", "targets " + dayJaguar.getTarget());
                // Placed where the jaguar is now (it strolls), 4 blocks off.
                BlockPos at = dayJaguar.blockPosition();
                WildCapybara near = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), new BlockPos(at.getX() + 4, a.getY(), at.getZ()), true);
                cleanup.add(near);
                SelfTest.laterCheck(12, "jaguar_day_range_6", () -> dayJaguar.getTarget() == near, () -> "targets " + dayJaguar.getTarget() + " dist " + dayJaguar.distanceTo(near) + " time " + level.getDayTime() + " los " + dayJaguar.hasLineOfSight(near));
            });

            // Arena 2 (puma): a capybara 3 blocks from the pool is safe from a puma.
            BlockPos c = arena(sky, 2).above();
            Puma nearPuma = SelfTest.spawn(level, ModEntities.PUMA.get(), c.offset(15, 0, 4), false);
            WildCapybara wet = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), c.offset(15, 0, 15), true);
            cleanup.add(nearPuma);
            cleanup.add(wet);
            SelfTest.laterCheck(40, "puma_ignores_near_water", () -> nearPuma.getTarget() == null, () -> "targets " + nearPuma.getTarget());

            // Arena 4 (puma, dry): no water within 32 blocks, so a capybara 14 away is fair game.
            BlockPos d = arena(sky, 4).above();
            Puma dryPuma = SelfTest.spawn(level, ModEntities.PUMA.get(), d.offset(5, 0, 20), false);
            WildCapybara dry = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), d.offset(19, 0, 20), true);
            cleanup.add(dryPuma);
            cleanup.add(dry);
            SelfTest.laterCheck(40, "puma_hunts_far_from_water", () -> dryPuma.getTarget() == dry, () -> "targets " + dryPuma.getTarget() + " dist " + dryPuma.distanceTo(dry) + " fromWater "
                    + com.capybarasurvival.world.WaterProximity.blocksFromWater(level, dry.blockPosition(), 32) + " los " + dryPuma.hasLineOfSight(dry)
                    + " ignoring " + dryPuma.isIgnoring(dry));

            // Arena 3: a puma's path never goes through water, even when the only way across is the channel.
            BlockPos e = arena(sky, 3).above();
            Puma pathPuma = SelfTest.spawn(level, ModEntities.PUMA.get(), e.offset(10, 0, 20), true);
            cleanup.add(pathPuma);
            SelfTest.later(5, () -> {
                Path path = pathPuma.getNavigation().createPath(e.offset(30, 0, 20), 0);
                boolean wet2 = false;
                if (path != null) for (int i = 0; i < path.getNodeCount(); i++) {
                    Node n = path.getNode(i);
                    if (level.getFluidState(new BlockPos(n.x, n.y, n.z)).is(FluidTags.WATER)) wet2 = true;
                }
                SelfTest.check(!wet2, "puma_never_paths_into_water", "path crosses water");
            });

            // Arena 5: a capybara alarmed by a jaguar runs for the pool.
            BlockPos f = arena(sky, 5).above();
            Jaguar scare = SelfTest.spawn(level, ModEntities.JAGUAR.get(), f.offset(5, 0, 20), true);
            WildCapybara runner = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), f.offset(22, 0, 20), false);
            cleanup.add(scare);
            cleanup.add(runner);
            SelfTest.later(5, () -> runner.alarm(scare));
            SelfTest.laterCheck(140, "capybara_flees_to_water_from_jaguar", () -> runner.isInWater() || runner.getX() > f.getX() + 28, () ->
                    "capybara at " + runner.blockPosition());

            // A predator kill ends the run with that predator as the cause.
            ServerPlayer victim = SelfTest.fakePlayer(level, f.offset(2, 0, 2));
            CapybaraPlayer.apply(victim);
            RunManager.get(level).newRun(victim);
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(victim, level.damageSources().mobAttack(scare)));
            RunStats ended = RunManager.get(level).lastEnded(victim.getUUID());
            SelfTest.check(ended != null && ended.cause == DeathCause.JAGUAR, "death_by_jaguar", "cause " + (ended == null ? "none" : ended.cause));
        });

        // A jaguar on your heels, then ten quiet seconds: one close escape. (Later, once arena 5's chunks are visible.)
        SelfTest.later(100, () -> {
            BlockPos f = arena(sky, 5).above();
                ServerPlayer escaper = SelfTest.fakePlayer(level, f.offset(36, 0, 36));
                CapybaraPlayer.apply(escaper);
                RunManager.get(level).newRun(escaper);
                Jaguar chaser = SelfTest.spawn(level, ModEntities.JAGUAR.get(), f.offset(37, 0, 36), true);
                chaser.setTarget(escaper);
                long t0 = level.getGameTime();
                com.capybarasurvival.run.RunEvents.trackEscape(escaper, t0);
                chaser.discard();
                com.capybarasurvival.run.RunEvents.trackEscape(escaper, t0 + 200);
                SelfTest.check(RunManager.get(level).current(escaper.getUUID()).closeEscapes == 1, "close_escape_counted",
                        "escapes " + RunManager.get(level).current(escaper.getUUID()).closeEscapes);
        });

        // Arena 1 (night): of a lone capybara and a herd of four, the same distance away, the jaguar picks the lone one.
        SelfTest.later(200, () -> {
            SelfTest.timeOfDay(level, 18000);
            BlockPos b = arena(sky, 1).above();
            Jaguar nightJaguar = SelfTest.spawn(level, ModEntities.JAGUAR.get(), b.offset(20, 0, 20), false);
            WildCapybara lone = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), b.offset(32, 0, 20), true);
            cleanup.add(nightJaguar);
            cleanup.add(lone);
            for (int i = 0; i < 4; i++) cleanup.add(SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), b.offset(8, 0, 19 + i), true));
            SelfTest.laterCheck(20, "jaguar_targets_isolated", () -> nightJaguar.getTarget() == lone, () -> "targets " + nightJaguar.getTarget());

            // Its herd barks at a predator in sight, and they all scatter.
            BlockPos h = arena(sky, 4).above();
            List<WildCapybara> herd = new ArrayList<>();
            for (int i = 0; i < 4; i++) herd.add(SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), h.offset(30, 0, 5 + i), false));
            Jaguar watcher = SelfTest.spawn(level, ModEntities.JAGUAR.get(), h.offset(30, 0, 20), true);
            cleanup.addAll(herd);
            cleanup.add(watcher);
            SelfTest.laterCheck(45, "herd_barks_and_scatters", () -> herd.stream().allMatch(WildCapybara::isFleeing), () ->
                    herd.stream().filter(WildCapybara::isFleeing).count() + " of 4 fleeing");
            SelfTest.later(60, () -> {
                SelfTest.timeOfDay(level, 1000);
                cleanup.forEach(Entity::discard);
            });
        });
    }
}
