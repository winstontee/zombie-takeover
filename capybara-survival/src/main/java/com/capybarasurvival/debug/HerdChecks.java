package com.capybarasurvival.debug;

import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.run.Respawn;
import com.capybarasurvival.spawn.HerdSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Selftest checks for Task 5: wild herds. */
final class HerdChecks {
    private HerdChecks() {}

    static int around(ServerLevel level, BlockPos pos, double r) {
        return level.getEntitiesOfClass(WildCapybara.class, new AABB(pos).inflate(r)).size();
    }

    static void run(ServerLevel level, BlockPos base) {
        SelfTest.platform(level, base, 12, 4, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
        int n = HerdSpawner.spawnHerd(level, base.offset(6, 1, 6), level.getRandom());
        int seen = around(level, base.offset(6, 1, 6), 8);
        SelfTest.check(n >= 4 && n <= 8 && seen == n, "herd_spawns_4_to_8", "spawned " + n + " found " + seen);
        SelfTest.laterCheck(40, "herd_stays_on_platform", () -> around(level, base.offset(6, 1, 6), 10) == n, () ->
                "found " + around(level, base.offset(6, 1, 6), 10) + " of " + n);

        BlockPos spot = Respawn.findSpot(level, base, 64, level.getRandom());
        Respawn.ensureHerd.accept(level, spot);
        SelfTest.later(40, () -> {
            int before = around(level, spot, 16);
            SelfTest.check(before >= 3, "respawn_has_herd", "capybaras near respawn " + before);
            int wide = around(level, spot, 48);
            Respawn.ensureHerd.accept(level, spot);
            // Counted wide: capybaras wander, and what matters is that no second herd appeared.
            SelfTest.laterCheck(40, "no_double_herd", () -> around(level, spot, 48) <= wide, () -> before + " -> " + around(level, spot, 16) + " at "
                    + level.getEntitiesOfClass(WildCapybara.class, new AABB(spot).inflate(48)).stream()
                    .map(c -> c.blockPosition().subtract(spot).toShortString() + (c.isAlive() ? "" : " dead") + (c.isFleeing() ? " fleeing" : ""))
                    .toList() + " spot " + spot);
        });
    }
}
