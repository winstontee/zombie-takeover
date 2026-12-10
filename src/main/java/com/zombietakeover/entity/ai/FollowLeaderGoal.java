package com.zombietakeover.entity.ai;

import com.zombietakeover.match.MatchManager;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Level 2: survivors keep close to the nearest human player within 24 blocks, stopping 3 blocks short. */
public class FollowLeaderGoal extends Goal {
    public static final double FOLLOW_RANGE = 24.0;
    public static final double STOP_AT = 3.0;
    private final PathfinderMob mob;
    private final double speed;
    private @Nullable Player leader;
    private int repath;

    public FollowLeaderGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The nearest human player within range, or null. */
    public static @Nullable Player leaderFor(PathfinderMob mob, double range) {
        Player best = null;
        double bestD = range * range;
        for (Player p : mob.level().players()) {
            if (!(p instanceof ServerPlayer sp) || !MatchManager.isHumanPlayer(sp)) continue;
            double d = mob.distanceToSqr(p);
            if (d < bestD) { bestD = d; best = p; }
        }
        return best;
    }

    @Override
    public boolean canUse() {
        if (mob.getTarget() != null || !MatchManager.isLevel2(mob.level())) return false;
        leader = leaderFor(mob, FOLLOW_RANGE);
        return leader != null && mob.distanceToSqr(leader) > STOP_AT * STOP_AT;
    }

    @Override
    public boolean canContinueToUse() {
        return leader != null && leader.isAlive() && mob.getTarget() == null && MatchManager.isHumanPlayer(leader)
                && mob.distanceToSqr(leader) > STOP_AT * STOP_AT && mob.distanceToSqr(leader) < FOLLOW_RANGE * FOLLOW_RANGE * 2.25;
    }

    @Override
    public void start() { repath = 0; }

    @Override
    public void stop() {
        leader = null;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (leader == null) return;
        mob.getLookControl().setLookAt(leader, 10f, mob.getMaxHeadXRot());
        if (--repath <= 0) {
            repath = 10;
            mob.getNavigation().moveTo(leader, speed);
        }
    }
}
