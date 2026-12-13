package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.world.WaterProximity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** Scatter after an alarm: into water from a jaguar or puma; away from water (and the predator) from a caiman or anaconda. */
public class HerdFleeGoal extends Goal {
    public static final int FLEE_TICKS = 200;
    private final PathfinderMob mob;
    private long fleeUntil;
    private @Nullable Vec3 target;

    public HerdFleeGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public void fleeFrom(Predator predator) {
        fleeUntil = mob.level().getGameTime() + FLEE_TICKS;
        target = predator.kind().aquatic() ? awayFromWater(predator) : toWater(predator);
        if (target != null) mob.getNavigation().moveTo(target.x, target.y, target.z, 1.6);
    }

    public boolean isFleeing() { return mob.level().getGameTime() < fleeUntil; }

    private @Nullable Vec3 toWater(Predator predator) {
        BlockPos w = WaterProximity.nearestWater(mob.level(), mob.blockPosition(), 16, 1);
        return w != null ? Vec3.atBottomCenterOf(w) : DefaultRandomPos.getPosAway(mob, 16, 7, predator.position());
    }

    private @Nullable Vec3 awayFromWater(Predator predator) {
        Vec3 best = null;
        for (int i = 0; i < 10; i++) {
            Vec3 v = DefaultRandomPos.getPosAway(mob, 16, 7, predator.position());
            if (v == null) continue;
            if (best == null) best = v;
            if (mob.level().getFluidState(BlockPos.containing(v)).isEmpty()
                    && WaterProximity.nearestWater(mob.level(), BlockPos.containing(v), 4, 1) == null) return v;
        }
        return best;
    }

    @Override
    public boolean canUse() { return isFleeing() && target != null; }

    @Override
    public boolean canContinueToUse() { return isFleeing() && !mob.getNavigation().isDone(); }

    @Override
    public void start() {
        if (target != null) mob.getNavigation().moveTo(target.x, target.y, target.z, 1.6);
    }
}
