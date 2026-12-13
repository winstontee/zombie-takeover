package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.WildCapybara;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/** A capybara that has wandered more than 8 blocks from the middle of its herd walks back. */
public class StayWithHerdGoal extends Goal {
    private final WildCapybara mob;
    private Vec3 centre;

    public StayWithHerdGoal(WildCapybara mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.getRandom().nextInt(20) != 0) return false;
        List<WildCapybara> herd = mob.level().getEntitiesOfClass(WildCapybara.class, mob.getBoundingBox().inflate(24), m -> m != mob);
        if (herd.isEmpty()) return false;
        double x = 0, y = 0, z = 0;
        for (WildCapybara m : herd) {
            x += m.getX();
            y += m.getY();
            z += m.getZ();
        }
        centre = new Vec3(x / herd.size(), y / herd.size(), z / herd.size());
        return mob.position().distanceToSqr(centre) > 8 * 8;
    }

    @Override
    public void start() { mob.getNavigation().moveTo(centre.x, centre.y, centre.z, 1.0); }

    @Override
    public boolean canContinueToUse() { return !mob.getNavigation().isDone() && mob.position().distanceToSqr(centre) > 4 * 4; }
}
