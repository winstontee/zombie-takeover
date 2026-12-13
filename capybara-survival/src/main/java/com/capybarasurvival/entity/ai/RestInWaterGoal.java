package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.world.WaterProximity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** At midday and in the evening, capybaras wade into nearby water and sit there a while. */
public class RestInWaterGoal extends Goal {
    private final WildCapybara mob;
    private BlockPos water;
    private int restTicks;

    public RestInWaterGoal(WildCapybara mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    static boolean restingHours(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return (t >= 5000 && t < 7000) || (t >= 11000 && t < 13000);
    }

    @Override
    public boolean canUse() {
        if (!restingHours(mob.level().getDayTime()) || mob.isFleeing() || mob.getRandom().nextInt(40) != 0) return false;
        water = WaterProximity.nearestWater(mob.level(), mob.blockPosition(), 12, 1);
        return water != null;
    }

    @Override
    public void start() {
        restTicks = 200 + mob.getRandom().nextInt(400);
        mob.getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 0.9);
    }

    @Override
    public boolean canContinueToUse() { return restTicks > 0 && !mob.isFleeing(); }

    @Override
    public void tick() {
        if (mob.isInWater()) {
            restTicks--;
            mob.getNavigation().stop();
            if (!mob.isSitting()) mob.setSitting(true);
        }
    }

    @Override
    public void stop() { mob.setSitting(false); }
}
