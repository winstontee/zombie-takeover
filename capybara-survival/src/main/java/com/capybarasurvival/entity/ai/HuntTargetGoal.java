package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.rules.HuntRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleFunction;

/**
 * Picks prey: of the capybaras (wild or players) it can see within range, the one with the fewest others around it.
 * Keeps the prey until it has been out of sight for {@code giveUpTicks}.
 */
public class HuntTargetGoal extends Goal {
    private final Predator mob;
    private final ToDoubleFunction<Predator> range;
    private final BiPredicate<Predator, LivingEntity> allowed;
    private final int giveUpTicks;
    private final boolean needsSight;
    private static final int SCAN_EVERY = 5;
    private long lastSeen;
    private int scanCooldown;

    public HuntTargetGoal(Predator mob, ToDoubleFunction<Predator> range, BiPredicate<Predator, LivingEntity> allowed, int giveUpTicks) {
        this(mob, range, allowed, giveUpTicks, true);
    }

    /**
     * @param needsSight false for the water ambushers: lying low in the water they can't see over the bank, but at
     *                   their few blocks of reach they feel prey moving at the edge.
     */
    public HuntTargetGoal(Predator mob, ToDoubleFunction<Predator> range, BiPredicate<Predator, LivingEntity> allowed, int giveUpTicks,
                          boolean needsSight) {
        this.needsSight = needsSight;
        this.mob = mob;
        this.range = range;
        this.allowed = allowed;
        this.giveUpTicks = giveUpTicks;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        // canUse runs every other tick at an offset that depends on the entity id, so count down instead of using tickCount.
        if (mob.getTarget() != null || --scanCooldown > 0) return false;
        scanCooldown = SCAN_EVERY;
        double r = range.applyAsDouble(mob);
        if (r <= 0) return false;
        List<LivingEntity> seen = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(r),
                e -> Predator.isPrey(e) && mob.distanceToSqr(e) <= r * r && !mob.isIgnoring(e)
                        && (!needsSight || mob.hasLineOfSight(e)) && allowed.test(mob, e));
        seen.sort((a, b) -> Double.compare(mob.distanceToSqr(a), mob.distanceToSqr(b)));
        LivingEntity pick = HuntRules.mostIsolated(seen, HuntTargetGoal::neighbours).orElse(null);
        if (pick == null) return false;
        mob.setTarget(pick);
        return true;
    }

    /** Other capybaras within 8 blocks of {@code e}. */
    static int neighbours(LivingEntity e) {
        return e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(8),
                o -> o != e && o.isAlive() && (o instanceof WildCapybara || (o instanceof Player p && CapybaraPlayer.hasCapybaraBody(p)))
                        && o.distanceToSqr(e) <= 64).size();
    }

    @Override
    public void start() { lastSeen = mob.level().getGameTime(); }

    @Override
    public boolean canContinueToUse() {
        LivingEntity t = mob.getTarget();
        if (t == null || !t.isAlive() || mob.isIgnoring(t) || !Predator.isPrey(t)) return false;
        long now = mob.level().getGameTime();
        if (!needsSight || mob.getSensing().hasLineOfSight(t)) lastSeen = now;
        return now - lastSeen < giveUpTicks;
    }

    @Override
    public void stop() {
        mob.setTarget(null);
        mob.setStalking(false);
    }
}
