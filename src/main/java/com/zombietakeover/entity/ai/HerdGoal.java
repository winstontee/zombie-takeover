package com.zombietakeover.entity.ai;

import com.zombietakeover.entity.ZombieFollower;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** With nobody in sight, a zombie now and then shambles over to the nearest group of zombies. */
public class HerdGoal extends Goal {
    private final ZombieFollower mob;
    private double[] dest;
    private int ticks;

    public HerdGoal(ZombieFollower mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.getTarget() != null || mob.getRandom().nextInt(40) != 0) return false;
        List<double[]> others = new ArrayList<>();
        for (ZombieFollower z : mob.level().getEntitiesOfClass(ZombieFollower.class, new AABB(mob.blockPosition()).inflate(Herding.RANGE),
                z -> z != mob && z.isAlive())) {
            others.add(new double[]{z.getX(), z.getZ()});
        }
        dest = Herding.destination(new double[]{mob.getX(), mob.getZ()}, others);
        return dest != null;
    }

    @Override
    public boolean canContinueToUse() {
        return dest != null && mob.getTarget() == null && ticks < 400
                && Math.hypot(mob.getX() - dest[0], mob.getZ() - dest[1]) > 3;
    }

    @Override
    public void start() {
        ticks = 0;
        walk();
    }

    private void walk() { mob.getNavigation().moveTo(dest[0], mob.getY(), dest[1], 0.9); }

    @Override
    public void tick() {
        // Re-plan now and then: one plan only reaches as far as the follow range.
        if (++ticks % 40 == 0 || mob.getNavigation().isDone()) walk();
    }

    @Override
    public void stop() {
        dest = null;
        mob.getNavigation().stop();
    }
}
