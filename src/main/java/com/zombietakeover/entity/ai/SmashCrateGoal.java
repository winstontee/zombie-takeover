package com.zombietakeover.entity.ai;

import com.zombietakeover.block.SupplyCrateBlock;
import com.zombietakeover.city.Lot;
import com.zombietakeover.entity.Sides;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.world.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Wrecker zombies go for the nearest standing market or depot crate and smash it, a hit a second. They only turn to
 * fight a person who comes right up close, and give up on a crate they can't reach.
 */
public class SmashCrateGoal extends Goal {
    static final double SEARCH_RANGE = 64.0;
    static final double PERSON_TOO_CLOSE = 4.0;
    static final double REACH = 2.2;
    static final int HIT_INTERVAL = 20;
    static final int GIVE_UP_TICKS = 600;

    private final ZombieFollower mob;
    private @Nullable BlockPos crate;
    private @Nullable BlockPos skipped;
    private int ticks, cooldown;

    public SmashCrateGoal(ZombieFollower mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        if (!mob.isWrecker() || mob.getRandom().nextInt(10) != 0 || personClose()) return false;
        // Supplies don't matter once the city has fallen: in Level 2 every zombie hunts.
        if (com.zombietakeover.match.MatchManager.isLevel2(mob.level())) return false;
        crate = nearestCrate();
        return crate != null;
    }

    @Override
    public boolean canContinueToUse() {
        return crate != null && isCrate(crate) && !personClose() && ticks < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        ticks = 0;
        mob.setTarget(null);
        moveToCrate();
    }

    @Override
    public void stop() {
        if (crate != null && ticks >= GIVE_UP_TICKS) { skipped = crate; cooldown = 200; }
        crate = null;
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        if (crate == null) return;
        ticks++;
        Vec3 c = Vec3.atCenterOf(crate);
        mob.getLookControl().setLookAt(c.x, c.y, c.z);
        boolean inReach = mob.position().add(0, 0.5, 0).distanceTo(c) <= REACH;
        if (!inReach) {
            if (ticks % 20 == 0 || mob.getNavigation().isDone()) moveToCrate();
            return;
        }
        mob.getNavigation().stop();
        if (ticks % HIT_INTERVAL == 0 && mob.level() instanceof ServerLevel sl && MatchManager.get(sl) instanceof MatchManager m) {
            mob.swing(InteractionHand.MAIN_HAND);
            if (m.hitCrate(crate, mob)) crate = null;
        }
    }

    private void moveToCrate() {
        if (crate != null) mob.getNavigation().moveTo(crate.getX() + 0.5, crate.getY(), crate.getZ() + 0.5, 1.1);
    }

    private boolean personClose() {
        AABB box = mob.getBoundingBox().inflate(PERSON_TOO_CLOSE);
        return !mob.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && Sides.isHuman(e)
                && e.distanceTo(mob) <= PERSON_TOO_CLOSE).isEmpty();
    }

    private boolean isCrate(BlockPos pos) {
        return mob.level().getBlockState(pos).getBlock() instanceof SupplyCrateBlock;
    }

    private @Nullable BlockPos nearestCrate() {
        if (!(mob.level() instanceof ServerLevel sl) || !(MatchManager.get(sl) instanceof MatchManager m)) return null;
        BlockPos best = null;
        double bestD = SEARCH_RANGE * SEARCH_RANGE;
        for (Lot lot : m.layout().lots()) {
            if (!lot.isSupplySite()) continue;
            for (int[] c : m.layout().crates(lot)) {
                BlockPos pos = new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]);
                if (pos.equals(skipped) || !isCrate(pos)) continue;
                double d = mob.distanceToSqr(Vec3.atCenterOf(pos));
                if (d < bestD) { bestD = d; best = pos; }
            }
        }
        return best;
    }
}
