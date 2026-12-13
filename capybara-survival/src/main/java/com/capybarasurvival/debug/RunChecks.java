package com.capybarasurvival.debug;

import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.player.GrazeTracker;
import com.capybarasurvival.rules.DeathCause;
import com.capybarasurvival.rules.RunStats;
import com.capybarasurvival.run.Respawn;
import com.capybarasurvival.run.RunManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Selftest checks for Task 4: runs, days and death. */
final class RunChecks {
    private RunChecks() {}

    static void run(ServerLevel level, BlockPos base) {
        SelfTest.platform(level, base, 8, 4, Blocks.STONE.defaultBlockState());
        RunManager runs = RunManager.get(level);
        ServerPlayer p = SelfTest.fakePlayer(level, base.above());
        CapybaraPlayer.apply(p);
        runs.newRun(p);
        long now = level.getDayTime();
        SelfTest.check(runs.current(p.getUUID()).days(now) == 1, "run_starts_day1", "day " + runs.current(p.getUUID()).days(now));
        SelfTest.check(runs.day(p) == 1, "run_day_from_level", "day " + runs.day(p));
        level.setDayTime(now + 24000);
        SelfTest.check(runs.day(p) == 2, "run_day_advances", "day " + runs.day(p));

        BlockPos melon = base.offset(1, 1, 0);
        level.setBlockAndUpdate(melon, Blocks.MELON.defaultBlockState());
        GrazeTracker.start(p, melon);
        SelfTest.laterCheck(25, "run_counts_grazing", () -> runs.current(p.getUUID()).grazed == 1, () ->
                "grazed " + runs.current(p.getUUID()).grazed);

        SelfTest.later(30, () -> {
            // Fake players are invulnerable and ignore die(), so fire the death the way LivingEntity.die does.
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(p, level.damageSources().fall()));
            RunStats ended = runs.lastEnded(p.getUUID());
            SelfTest.check(ended != null && ended.cause == DeathCause.FALLING, "death_records_cause",
                    "ended " + (ended == null ? "none" : ended.cause));
            SelfTest.check(runs.best(p.getUUID()) == 2, "best_kept", "best " + runs.best(p.getUUID()));
            runs.newRun(p);
            SelfTest.check(runs.current(p.getUUID()).grazed == 0 && runs.day(p) == 1, "newrun_resets",
                    "grazed " + runs.current(p.getUUID()).grazed + " day " + runs.day(p));
            SelfTest.check(runs.best(p.getUUID()) == 2, "best_survives_new_run", "best " + runs.best(p.getUUID()));
            runs.current(p.getUUID()).grazed = 7;
            int ran;
            try {
                ran = level.getServer().getCommands().getDispatcher().execute("capybara newrun",
                        p.createCommandSourceStack().withPermission(2).withSuppressedOutput());
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                ran = -1;
            }
            SelfTest.check(ran == 1 && runs.current(p.getUUID()).grazed == 0, "newrun_command", "ran " + ran + " grazed " + runs.current(p.getUUID()).grazed);
            level.setDayTime(now);
        });

        BlockPos spot = Respawn.findSpot(level, base, 64, level.getRandom());
        double dist = Math.sqrt(spot.distSqr(new BlockPos(base.getX(), spot.getY(), base.getZ())));
        SelfTest.check(dist >= 64 && level.getBlockState(spot.below()).isSolid() && level.getFluidState(spot).isEmpty()
                        && level.getBlockState(spot).isAir(),
                "respawn_far_with_herd", "spot " + spot + " dist " + (int) dist + " below " + level.getBlockState(spot.below()));
    }
}
