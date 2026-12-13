package com.capybarasurvival.debug;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.rules.PredatorCaps;
import com.capybarasurvival.rules.PredatorKind;
import com.capybarasurvival.run.Respawn;
import com.capybarasurvival.run.RunManager;
import com.capybarasurvival.world.WaterProximity;
import com.capybarasurvival.spawn.PredatorSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Map;

/** Selftest checks for Task 8: predator spawning around a player on the ground near world spawn. Runs after the others. */
final class SpawnChecks {
    private SpawnChecks() {}

    static int loaded(ServerLevel level, BlockPos c) {
        int n = 0;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (level.hasChunk((c.getX() >> 4) + dx, (c.getZ() >> 4) + dz)) n++;
        return n;
    }

    static void run(ServerLevel level, int startTick) {
        SelfTest.later(startTick, () -> {
            // A new capybara's first life starts by water, even when the world spawn is dry.
            BlockPos spawn = Respawn.firstSpot(level);
            SelfTest.check(WaterProximity.blocksFromWater(level, spawn, 8) <= 8, "first_spawn_near_water",
                    "first spawn " + spawn + " is " + WaterProximity.blocksFromWater(level, spawn, 8) + " from water");
            SelfTest.forceLoad(level, spawn.offset(-96, 0, -96), 192);
            SelfTest.later(200, () -> {
                BlockPos ground = spawn;
                ServerPlayer p = SelfTest.fakePlayer(level, ground);
                CapybaraPlayer.apply(p);
                RunManager.get(level).newRun(p);
                for (int i = 0; i < 40; i++) PredatorSpawner.tickFor(level, p);
                List<Predator> near = PredatorSpawner.predatorsNear(level, p.blockPosition());
                SelfTest.check(near.size() >= 3, "spawner_fills_caps", "only " + near.size() + " predators: " + PredatorSpawner.countByKind(near) + " loaded chunks within 64: " + loaded(level, ground)
                        + " water " + WaterProximity.blocksFromWater(level, ground, 32));
                Map<PredatorKind, Integer> caps = PredatorCaps.caps(RunManager.get(level).day(p));
                Map<PredatorKind, Integer> counts = PredatorSpawner.countByKind(near);
                SelfTest.check(counts.entrySet().stream().allMatch(e -> e.getValue() <= caps.get(e.getKey())), "spawner_respects_caps",
                        counts + " over " + caps);
                SelfTest.check(near.stream().allMatch(m -> m.distanceTo(p) >= PredatorSpawner.MIN_DISTANCE - 1), "predators_spawn_far",
                        near.stream().map(m -> m.kind() + "@" + (int) m.distanceTo(p)).toList().toString());
                SelfTest.check(near.stream().noneMatch(m -> PredatorSpawner.inView(level, p, m.blockPosition())), "predators_spawn_out_of_sight",
                        "a predator spawned in view");

                level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
                int before = PredatorSpawner.predatorsNear(level, p.blockPosition()).size();
                for (int i = 0; i < 10; i++) PredatorSpawner.tickFor(level, p);
                SelfTest.check(PredatorSpawner.predatorsNear(level, p.blockPosition()).size() <= before, "peaceful_no_new_predators", "spawned on peaceful");
                SelfTest.laterCheck(20, "peaceful_removes_predators", () -> PredatorSpawner.predatorsNear(level, p.blockPosition()).isEmpty(),
                        () -> PredatorSpawner.predatorsNear(level, p.blockPosition()).size() + " predators left");
                SelfTest.later(25, () -> {
                    level.getServer().setDifficulty(Difficulty.NORMAL, true);
                    PredatorSpawner.predatorsNear(level, p.blockPosition()).forEach(net.minecraft.world.entity.Entity::discard);
                });
            });
        });
    }
}
